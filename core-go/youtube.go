package auracore

import (
	"bytes"
	"encoding/json"
	"fmt"
	"io"
	"net/http"
	"net/url"
	"strconv"
	"strings"
	"time"
)

var ytHTTPClient = &http.Client{
	Timeout: 15 * time.Second,
}

type innertubeClientCfg struct {
	Name        string
	ClientID    string
	Version     string
	UserAgent   string
	OSName      string
	OSVersion   string
	DeviceMake  string
	DeviceModel string
	AndroidSDK  int
	EmbedURL    string
}

var playerClients = []innertubeClientCfg{
	{
		Name:        "ANDROID_VR",
		ClientID:    "28",
		Version:     "1.61.48",
		UserAgent:   "com.google.android.apps.youtube.vr.oculus/1.61.48 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
		OSName:      "Android",
		OSVersion:   "12L",
		DeviceMake:  "Oculus",
		DeviceModel: "Quest 3",
		AndroidSDK:  32,
	},
	{
		Name:        "ANDROID_VR",
		ClientID:    "28",
		Version:     "1.60.19",
		UserAgent:   "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
		OSName:      "Android",
		OSVersion:   "12L",
		DeviceMake:  "Oculus",
		DeviceModel: "Quest 3",
		AndroidSDK:  32,
	},
	{
		Name:      "IOS",
		ClientID:  "5",
		Version:   "20.10.4",
		UserAgent: "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
		OSName:    "iOS",
		OSVersion: "18.3.2.22D82",
		DeviceMake: "Apple",
		DeviceModel: "iPhone16,2",
	},
	{
		Name:        "ANDROID_MUSIC",
		ClientID:    "21",
		Version:     "7.27.52",
		UserAgent:   "com.google.android.apps.youtube.music/7.27.52 (Linux; U; Android 14; en_US) gzip",
		OSName:      "Android",
		OSVersion:   "14",
		DeviceMake:  "Google",
		DeviceModel: "Pixel 8",
		AndroidSDK:  34,
	},
	{
		Name:        "ANDROID",
		ClientID:    "3",
		Version:     "20.10.38",
		UserAgent:   "com.google.android.youtube/20.10.38 (Linux; U; Android 14; en_US) gzip",
		OSName:      "Android",
		OSVersion:   "14",
		DeviceMake:  "Google",
		DeviceModel: "Pixel 8",
		AndroidSDK:  34,
	},
	{
		Name:      "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
		ClientID:  "85",
		Version:   "2.0",
		UserAgent: "Mozilla/5.0 (Cobalt) AppleWebKit/537.36",
		EmbedURL:  "https://www.youtube.com/",
	},
}

// SearchTracks queries YouTube InnerTube search directly from the device and returns JSON []Track.
func SearchTracks(query string) (string, error) {
	tracks, err := searchTracksInternal(query, 20)
	if err != nil {
		return "[]", err
	}
	b, err := json.Marshal(tracks)
	return string(b), err
}

// GetHomeFeed fetches curated music categories directly from YouTube without any backend VPS.
func GetHomeFeed() (string, error) {
	type result struct {
		key    string
		tracks []Track
	}
	ch := make(chan result, 3)

	queries := map[string]string{
		"featured": "lagu pop indonesia terbaru 2026 official audio",
		"chill":    "musik santai akustik indie indonesia",
		"trending": "lagu indonesia viral trending 2026",
	}

	for k, q := range queries {
		go func(key, query string) {
			t, _ := searchTracksInternal(query, 10)
			ch <- result{key: key, tracks: t}
		}(k, q)
	}

	feed := HomeFeed{
		Featured: []Track{},
		Chill:    []Track{},
		Trending: []Track{},
	}
	for i := 0; i < 3; i++ {
		res := <-ch
		switch res.key {
		case "featured":
			feed.Featured = res.tracks
		case "chill":
			feed.Chill = res.tracks
		case "trending":
			feed.Trending = res.tracks
		}
	}

	b, err := json.Marshal(feed)
	return string(b), err
}

// ResolveAudioStream resolves the best audio-only stream URL for a YouTube video ID and returns JSON AudioStream.
func ResolveAudioStream(videoID string) (string, error) {
	stream, err := resolveAudioStreamInternal(videoID)
	if err != nil {
		return "", err
	}
	b, err := json.Marshal(stream)
	return string(b), err
}

func searchTracksInternal(query string, limit int) ([]Track, error) {
	q := strings.TrimSpace(query)
	if q == "" {
		return []Track{}, nil
	}

	payload := map[string]any{
		"context": map[string]any{
			"client": map[string]any{
				"clientName":    "WEB",
				"clientVersion": "2.20250101.00.00",
				"hl":            "id",
				"gl":            "ID",
			},
		},
		"query": q,
	}

	bodyBytes, _ := json.Marshal(payload)
	req, err := http.NewRequest(http.MethodPost, "https://www.youtube.com/youtubei/v1/search?prettyPrint=false", bytes.NewReader(bodyBytes))
	if err != nil {
		return nil, err
	}
	req.Header.Set("Content-Type", "application/json")
	req.Header.Set("Origin", "https://www.youtube.com")
	req.Header.Set("Referer", "https://www.youtube.com/")
	req.Header.Set("X-YouTube-Client-Name", "1")
	req.Header.Set("X-YouTube-Client-Version", "2.20250101.00.00")
	req.Header.Set("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")

	resp, err := ytHTTPClient.Do(req)
	if err != nil {
		return nil, err
	}
	defer resp.Body.Close()

	if resp.StatusCode != http.StatusOK {
		return nil, fmt.Errorf("youtube search HTTP %d", resp.StatusCode)
	}

	raw, err := io.ReadAll(resp.Body)
	if err != nil {
		return nil, err
	}

	var root any
	if err := json.Unmarshal(raw, &root); err != nil {
		return nil, err
	}

	tracks := make([]Track, 0, limit)
	seen := make(map[string]bool)
	extractVideoRenderers(root, &tracks, seen, limit)
	return tracks, nil
}

func extractVideoRenderers(node any, out *[]Track, seen map[string]bool, limit int) {
	if len(*out) >= limit {
		return
	}
	switch v := node.(type) {
	case map[string]any:
		if vr, ok := v["videoRenderer"].(map[string]any); ok {
			if tr, ok := parseVideoRenderer(vr); ok && !seen[tr.ID] {
				seen[tr.ID] = true
				*out = append(*out, tr)
			}
		}
		for _, child := range v {
			if len(*out) >= limit {
				return
			}
			extractVideoRenderers(child, out, seen, limit)
		}
	case []any:
		for _, child := range v {
			if len(*out) >= limit {
				return
			}
			extractVideoRenderers(child, out, seen, limit)
		}
	}
}

func parseVideoRenderer(vr map[string]any) (Track, bool) {
	id, _ := vr["videoId"].(string)
	if id == "" {
		return Track{}, false
	}

	title := readTextObj(vr["title"])
	if title == "" {
		return Track{}, false
	}

	artist := readTextObj(vr["ownerText"])
	if artist == "" {
		artist = readTextObj(vr["longBylineText"])
	}
	if artist == "" {
		artist = "YouTube Audio"
	}

	durationText := readTextObj(vr["lengthText"])
	if durationText == "" || strings.EqualFold(durationText, "LIVE") {
		if strings.EqualFold(durationText, "LIVE") {
			return Track{}, false
		}
		durationText = "0:00"
	}
	durationSec := parseDurationSeconds(durationText)

	thumb := fmt.Sprintf("https://i.ytimg.com/vi/%s/hqdefault.jpg", id)
	if thObj, ok := vr["thumbnail"].(map[string]any); ok {
		if arr, ok := thObj["thumbnails"].([]any); ok && len(arr) > 0 {
			if last, ok := arr[len(arr)-1].(map[string]any); ok {
				if u, ok := last["url"].(string); ok && u != "" {
					thumb = u
				}
			}
		}
	}

	return Track{
		ID:           id,
		Title:        title,
		Artist:       artist,
		DurationText: durationText,
		DurationSec:  durationSec,
		ThumbnailURL: thumb,
		IsLocal:      false,
	}, true
}

func readTextObj(v any) string {
	m, ok := v.(map[string]any)
	if !ok {
		return ""
	}
	if s, ok := m["simpleText"].(string); ok && s != "" {
		return s
	}
	if runs, ok := m["runs"].([]any); ok {
		var sb strings.Builder
		for _, r := range runs {
			if rm, ok := r.(map[string]any); ok {
				if t, ok := rm["text"].(string); ok {
					sb.WriteString(t)
				}
			}
		}
		return sb.String()
	}
	return ""
}

func parseDurationSeconds(d string) int64 {
	parts := strings.Split(strings.TrimSpace(d), ":")
	var total int64
	for _, p := range parts {
		n, err := strconv.ParseInt(p, 10, 64)
		if err != nil {
			return 0
		}
		total = total*60 + n
	}
	return total
}

func resolveAudioStreamInternal(videoID string) (AudioStream, error) {
	videoID = extractVideoID(videoID)
	if videoID == "" {
		return AudioStream{}, fmt.Errorf("invalid video id")
	}

	var errs []string
	for _, cfg := range playerClients {
		stream, err := fetchPlayerWithClient(videoID, cfg)
		if err == nil && stream.StreamURL != "" {
			registerCachedStream(videoID, stream.StreamURL, stream.UserAgent, stream.MimeType)
			stream.ProxyURL = getProxyURL(videoID)
			return stream, nil
		}
		if err != nil {
			errs = append(errs, fmt.Sprintf("%s:%v", cfg.Name, err))
		}
	}

	if len(errs) == 0 {
		return AudioStream{}, fmt.Errorf("no audio stream found")
	}
	return AudioStream{}, fmt.Errorf("all clients failed (%s)", strings.Join(errs, "; "))
}

func fetchPlayerWithClient(videoID string, cfg innertubeClientCfg) (AudioStream, error) {
	clientMap := map[string]any{
		"clientName":    cfg.Name,
		"clientVersion": cfg.Version,
		"hl":            "id",
		"gl":            "ID",
	}
	if cfg.OSName != "" {
		clientMap["osName"] = cfg.OSName
	}
	if cfg.OSVersion != "" {
		clientMap["osVersion"] = cfg.OSVersion
	}
	if cfg.DeviceMake != "" {
		clientMap["deviceMake"] = cfg.DeviceMake
	}
	if cfg.DeviceModel != "" {
		clientMap["deviceModel"] = cfg.DeviceModel
	}
	if cfg.AndroidSDK > 0 {
		clientMap["androidSdkVersion"] = cfg.AndroidSDK
	}

	ctxMap := map[string]any{
		"client": clientMap,
	}
	if cfg.EmbedURL != "" {
		ctxMap["thirdParty"] = map[string]any{
			"embedUrl": cfg.EmbedURL,
		}
	}

	payload := map[string]any{
		"context":        ctxMap,
		"videoId":        videoID,
		"contentCheckOk": true,
		"racyCheckOk":    true,
	}

	bodyBytes, _ := json.Marshal(payload)
	endpoint := "https://www.youtube.com/youtubei/v1/player?prettyPrint=false"
	if cfg.Name == "ANDROID_MUSIC" {
		endpoint = "https://music.youtube.com/youtubei/v1/player?prettyPrint=false"
	}

	req, err := http.NewRequest(http.MethodPost, endpoint, bytes.NewReader(bodyBytes))
	if err != nil {
		return AudioStream{}, err
	}
	req.Header.Set("Content-Type", "application/json")
	req.Header.Set("User-Agent", cfg.UserAgent)
	req.Header.Set("X-YouTube-Client-Name", cfg.ClientID)
	req.Header.Set("X-YouTube-Client-Version", cfg.Version)
	req.Header.Set("Origin", "https://www.youtube.com")
	req.Header.Set("Referer", "https://www.youtube.com/")

	resp, err := ytHTTPClient.Do(req)
	if err != nil {
		return AudioStream{}, err
	}
	defer resp.Body.Close()

	if resp.StatusCode != http.StatusOK {
		return AudioStream{}, fmt.Errorf("HTTP %d", resp.StatusCode)
	}

	var parsed struct {
		PlayabilityStatus struct {
			Status string `json:"status"`
			Reason string `json:"reason"`
		} `json:"playabilityStatus"`
		VideoDetails struct {
			VideoID       string `json:"videoId"`
			Title         string `json:"title"`
			Author        string `json:"author"`
			LengthSeconds string `json:"lengthSeconds"`
			Thumbnail     struct {
				Thumbnails []struct {
					URL string `json:"url"`
				} `json:"thumbnails"`
			} `json:"thumbnail"`
		} `json:"videoDetails"`
		StreamingData struct {
			Formats []struct {
				Itag     int    `json:"itag"`
				URL      string `json:"url"`
				MimeType string `json:"mimeType"`
				Bitrate  int64  `json:"bitrate"`
			} `json:"formats"`
			AdaptiveFormats []struct {
				Itag      int    `json:"itag"`
				URL       string `json:"url"`
				MimeType  string `json:"mimeType"`
				Bitrate   int64  `json:"bitrate"`
				AudioQual string `json:"audioQuality"`
			} `json:"adaptiveFormats"`
		} `json:"streamingData"`
	}

	if err := json.NewDecoder(resp.Body).Decode(&parsed); err != nil {
		return AudioStream{}, err
	}

	bestURL := ""
	bestMime := ""
	var bestBitrate int64 = -1
	bestScore := -1

	// 1. Strongly prefer audio-only adaptive formats (AAC/M4A & Opus)
	for _, f := range parsed.StreamingData.AdaptiveFormats {
		if f.URL == "" || !strings.HasPrefix(f.MimeType, "audio/") {
			continue
		}
		score := 1
		if strings.Contains(f.MimeType, "audio/mp4") {
			score = 3
		} else if strings.Contains(f.MimeType, "opus") {
			score = 2
		}
		if score > bestScore || (score == bestScore && f.Bitrate > bestBitrate) {
			bestScore = score
			bestBitrate = f.Bitrate
			bestURL = f.URL
			bestMime = strings.Split(f.MimeType, ";")[0]
		}
	}

	// 2. Fallback to progressive formats if audio-only URL is absent (ExoPlayer plays audio track without rendering video)
	if bestURL == "" {
		for _, f := range parsed.StreamingData.Formats {
			if f.URL == "" {
				continue
			}
			if bestURL == "" || f.Bitrate < bestBitrate {
				bestURL = f.URL
				bestBitrate = f.Bitrate
				bestMime = strings.Split(f.MimeType, ";")[0]
			}
		}
	}

	if bestURL == "" {
		return AudioStream{}, fmt.Errorf("status=%s reason=%s (no direct url)", parsed.PlayabilityStatus.Status, parsed.PlayabilityStatus.Reason)
	}

	durSec, _ := strconv.ParseInt(parsed.VideoDetails.LengthSeconds, 10, 64)
	thumb := fmt.Sprintf("https://i.ytimg.com/vi/%s/hqdefault.jpg", videoID)
	if n := len(parsed.VideoDetails.Thumbnail.Thumbnails); n > 0 {
		thumb = parsed.VideoDetails.Thumbnail.Thumbnails[n-1].URL
	}

	return AudioStream{
		VideoID:      videoID,
		Title:        parsed.VideoDetails.Title,
		Artist:       parsed.VideoDetails.Author,
		ThumbnailURL: thumb,
		StreamURL:    bestURL,
		MimeType:     bestMime,
		Bitrate:      bestBitrate,
		DurationSec:  durSec,
		UserAgent:    cfg.UserAgent,
	}, nil
}

func extractVideoID(input string) string {
	s := strings.TrimSpace(input)
	if !strings.Contains(s, "http") && !strings.Contains(s, "/") {
		return s
	}
	u, err := url.Parse(s)
	if err != nil {
		return s
	}
	if strings.Contains(u.Host, "youtu.be") {
		return strings.Trim(u.Path, "/")
	}
	if v := u.Query().Get("v"); v != "" {
		return v
	}
	parts := strings.Split(strings.Trim(u.Path, "/"), "/")
	if len(parts) >= 2 && (parts[0] == "shorts" || parts[0] == "embed" || parts[0] == "live") {
		return parts[1]
	}
	return s
}
