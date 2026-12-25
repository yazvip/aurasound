package auracore

import (
	"encoding/json"
	"testing"
)

func TestStorageAndProxy(t *testing.T) {
	dir := t.TempDir()
	if err := InitStorage(dir); err != nil {
		t.Fatalf("InitStorage failed: %v", err)
	}

	track := Track{
		ID:           "dQw4w9WgXcQ",
		Title:        "Midnight Velvet",
		Artist:       "Aura Ensemble",
		DurationText: "3:42",
		DurationSec:  222,
		ThumbnailURL: "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
	}
	b, _ := json.Marshal(track)

	fav, err := ToggleFavorite(string(b))
	if err != nil || !fav {
		t.Fatalf("expected favorite=true, got %v, err=%v", fav, err)
	}
	if !IsFavorite(track.ID) {
		t.Fatalf("expected IsFavorite to be true")
	}

	if err := AddHistory(string(b)); err != nil {
		t.Fatalf("AddHistory failed: %v", err)
	}

	plJSON, err := CreatePlaylist("Late Night Drive")
	if err != nil {
		t.Fatalf("CreatePlaylist failed: %v", err)
	}
	var pl Playlist
	if err := json.Unmarshal([]byte(plJSON), &pl); err != nil {
		t.Fatalf("Unmarshal playlist failed: %v", err)
	}
	if err := AddToPlaylist(pl.ID, string(b)); err != nil {
		t.Fatalf("AddToPlaylist failed: %v", err)
	}

	port, err := StartLocalProxy()
	if err != nil || port <= 0 {
		t.Fatalf("StartLocalProxy failed: port=%d err=%v", port, err)
	}
}

func TestExtractVideoID(t *testing.T) {
	cases := map[string]string{
		"dQw4w9WgXcQ":                                  "dQw4w9WgXcQ",
		"https://www.youtube.com/watch?v=dQw4w9WgXcQ":  "dQw4w9WgXcQ",
		"https://youtu.be/dQw4w9WgXcQ?si=abc":          "dQw4w9WgXcQ",
		"https://youtube.com/shorts/dQw4w9WgXcQ":       "dQw4w9WgXcQ",
	}
	for in, want := range cases {
		if got := extractVideoID(in); got != want {
			t.Fatalf("extractVideoID(%q) = %q, want %q", in, got, want)
		}
	}
}
