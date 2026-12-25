package auracore

import (
	"fmt"
	"io"
	"net"
	"net/http"
	"strings"
	"sync"
	"time"
)

type cachedStream struct {
	URL       string
	UserAgent string
	MimeType  string
	UpdatedAt time.Time
}

var (
	proxyMu     sync.RWMutex
	proxyPort   int
	streamCache = make(map[string]cachedStream)
	proxyClient = &http.Client{
		Timeout: 0,
		CheckRedirect: func(req *http.Request, via []*http.Request) error {
			if len(via) >= 10 {
				return fmt.Errorf("too many redirects")
			}
			// Preserve User-Agent on redirects to googlevideo regional nodes
			if ua := via[0].Header.Get("User-Agent"); ua != "" && req.Header.Get("User-Agent") == "" {
				req.Header.Set("User-Agent", ua)
			}
			return nil
		},
	}
)

// StartLocalProxy starts an in-process HTTP loopback proxy on 127.0.0.1 for smooth audio streaming & seeking.
func StartLocalProxy() (int, error) {
	proxyMu.Lock()
	defer proxyMu.Unlock()

	if proxyPort > 0 {
		return proxyPort, nil
	}

	ln, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		return 0, err
	}

	addr, ok := ln.Addr().(*net.TCPAddr)
	if !ok {
		_ = ln.Close()
		return 0, fmt.Errorf("failed to resolve tcp addr")
	}
	proxyPort = addr.Port

	mux := http.NewServeMux()
	mux.HandleFunc("/stream", handleStreamProxy)

	srv := &http.Server{
		Handler:           mux,
		ReadHeaderTimeout: 10 * time.Second,
	}
	go func() {
		_ = srv.Serve(ln)
	}()

	return proxyPort, nil
}

func registerCachedStream(videoID, streamURL, userAgent, mimeType string) {
	proxyMu.Lock()
	defer proxyMu.Unlock()
	streamCache[videoID] = cachedStream{
		URL:       streamURL,
		UserAgent: userAgent,
		MimeType:  mimeType,
		UpdatedAt: time.Now(),
	}
}

func getProxyURL(videoID string) string {
	proxyMu.RLock()
	port := proxyPort
	proxyMu.RUnlock()
	if port <= 0 {
		p, err := StartLocalProxy()
		if err != nil {
			return ""
		}
		port = p
	}
	return fmt.Sprintf("http://127.0.0.1:%d/stream?id=%s", port, videoID)
}

func handleStreamProxy(w http.ResponseWriter, r *http.Request) {
	if r.Method != http.MethodGet && r.Method != http.MethodHead {
		http.Error(w, "method not allowed", http.StatusMethodNotAllowed)
		return
	}

	videoID := r.URL.Query().Get("id")
	if videoID == "" {
		http.Error(w, "missing id", http.StatusBadRequest)
		return
	}

	entry, ok := getValidCachedStream(videoID)
	if !ok {
		resolved, err := resolveAudioStreamInternal(videoID)
		if err != nil || resolved.StreamURL == "" {
			http.Error(w, fmt.Sprintf("resolve failed: %v", err), http.StatusBadGateway)
			return
		}
		entry = cachedStream{
			URL:       resolved.StreamURL,
			UserAgent: resolved.UserAgent,
			MimeType:  resolved.MimeType,
			UpdatedAt: time.Now(),
		}
	}

	resp, err := doUpstreamRequest(r, entry)
	if err != nil {
		http.Error(w, err.Error(), http.StatusBadGateway)
		return
	}

	// If cached URL expired/rejected (403/410), re-resolve once and retry
	if resp.StatusCode == http.StatusForbidden || resp.StatusCode == http.StatusGone {
		_ = resp.Body.Close()
		resolved, rErr := resolveAudioStreamInternal(videoID)
		if rErr == nil && resolved.StreamURL != "" {
			entry = cachedStream{
				URL:       resolved.StreamURL,
				UserAgent: resolved.UserAgent,
				MimeType:  resolved.MimeType,
				UpdatedAt: time.Now(),
			}
			resp, err = doUpstreamRequest(r, entry)
			if err != nil {
				http.Error(w, err.Error(), http.StatusBadGateway)
				return
			}
		} else {
			http.Error(w, fmt.Sprintf("upstream %d", http.StatusForbidden), http.StatusBadGateway)
			return
		}
	}
	defer resp.Body.Close()

	for _, hdr := range []string{"Content-Type", "Content-Length", "Content-Range", "Accept-Ranges"} {
		if v := resp.Header.Get(hdr); v != "" {
			w.Header().Set(hdr, v)
		}
	}
	if w.Header().Get("Content-Type") == "" && entry.MimeType != "" {
		w.Header().Set("Content-Type", entry.MimeType)
	}
	if w.Header().Get("Accept-Ranges") == "" {
		w.Header().Set("Accept-Ranges", "bytes")
	}

	w.WriteHeader(resp.StatusCode)
	if r.Method == http.MethodHead {
		return
	}
	_, _ = io.Copy(w, resp.Body)
}

func getValidCachedStream(videoID string) (cachedStream, bool) {
	proxyMu.RLock()
	defer proxyMu.RUnlock()
	entry, ok := streamCache[videoID]
	if !ok || time.Since(entry.UpdatedAt) > 90*time.Minute || entry.URL == "" {
		return cachedStream{}, false
	}
	return entry, true
}

func doUpstreamRequest(r *http.Request, entry cachedStream) (*http.Response, error) {
	req, err := http.NewRequestWithContext(r.Context(), r.Method, entry.URL, nil)
	if err != nil {
		return nil, err
	}
	if entry.UserAgent != "" {
		req.Header.Set("User-Agent", entry.UserAgent)
	}
	// Do not request compressed audio stream; googlevideo expects identity for Range requests
	req.Header.Set("Accept-Encoding", "identity")
	req.Header.Set("Accept", "*/*")
	if strings.Contains(entry.UserAgent, "Mozilla") {
		req.Header.Set("Origin", "https://www.youtube.com")
		req.Header.Set("Referer", "https://www.youtube.com/")
	}
	if rng := r.Header.Get("Range"); rng != "" {
		req.Header.Set("Range", rng)
	}
	return proxyClient.Do(req)
}
