package auracore

import (
	"encoding/json"
	"fmt"
	"os"
	"path/filepath"
	"sync"
	"time"
)

type storeData struct {
	Favorites []Track    `json:"favorites"`
	History   []Track    `json:"history"`
	Playlists []Playlist `json:"playlists"`
}

var (
	storeMu   sync.RWMutex
	storePath string
	store     = storeData{
		Favorites: []Track{},
		History:   []Track{},
		Playlists: []Playlist{},
	}
)

// InitStorage initializes local JSON persistence inside the app's private files directory.
func InitStorage(dataDir string) error {
	storeMu.Lock()
	defer storeMu.Unlock()

	if err := os.MkdirAll(dataDir, 0o755); err != nil {
		return err
	}
	storePath = filepath.Join(dataDir, "aurasound_store.json")

	raw, err := os.ReadFile(storePath)
	if err != nil {
		if os.IsNotExist(err) {
			return saveLocked()
		}
		return err
	}

	var loaded storeData
	if err := json.Unmarshal(raw, &loaded); err == nil {
		if loaded.Favorites == nil {
			loaded.Favorites = []Track{}
		}
		if loaded.History == nil {
			loaded.History = []Track{}
		}
		if loaded.Playlists == nil {
			loaded.Playlists = []Playlist{}
		}
		store = loaded
	}
	return nil
}

func saveLocked() error {
	if storePath == "" {
		return nil
	}
	b, err := json.MarshalIndent(store, "", "  ")
	if err != nil {
		return err
	}
	return os.WriteFile(storePath, b, 0o644)
}

func GetFavorites() (string, error) {
	storeMu.RLock()
	defer storeMu.RUnlock()
	b, err := json.Marshal(store.Favorites)
	return string(b), err
}

func IsFavorite(trackID string) bool {
	storeMu.RLock()
	defer storeMu.RUnlock()
	for _, t := range store.Favorites {
		if t.ID == trackID {
			return true
		}
	}
	return false
}

func ToggleFavorite(trackJSON string) (bool, error) {
	var t Track
	if err := json.Unmarshal([]byte(trackJSON), &t); err != nil {
		return false, err
	}

	storeMu.Lock()
	defer storeMu.Unlock()

	for i, existing := range store.Favorites {
		if existing.ID == t.ID {
			store.Favorites = append(store.Favorites[:i], store.Favorites[i+1:]...)
			_ = saveLocked()
			return false, nil
		}
	}

	store.Favorites = append([]Track{t}, store.Favorites...)
	_ = saveLocked()
	return true, nil
}

func GetHistory() (string, error) {
	storeMu.RLock()
	defer storeMu.RUnlock()
	b, err := json.Marshal(store.History)
	return string(b), err
}

func AddHistory(trackJSON string) error {
	var t Track
	if err := json.Unmarshal([]byte(trackJSON), &t); err != nil {
		return err
	}

	storeMu.Lock()
	defer storeMu.Unlock()

	filtered := make([]Track, 0, len(store.History)+1)
	filtered = append(filtered, t)
	for _, existing := range store.History {
		if existing.ID != t.ID {
			filtered = append(filtered, existing)
		}
	}
	if len(filtered) > 50 {
		filtered = filtered[:50]
	}
	store.History = filtered
	return saveLocked()
}

func GetPlaylists() (string, error) {
	storeMu.RLock()
	defer storeMu.RUnlock()
	b, err := json.Marshal(store.Playlists)
	return string(b), err
}

func CreatePlaylist(name string) (string, error) {
	storeMu.Lock()
	defer storeMu.Unlock()

	pl := Playlist{
		ID:        fmt.Sprintf("pl_%d", time.Now().UnixNano()),
		Name:      name,
		CreatedAt: time.Now().Unix(),
		Tracks:    []Track{},
	}
	store.Playlists = append([]Playlist{pl}, store.Playlists...)
	if err := saveLocked(); err != nil {
		return "", err
	}
	b, err := json.Marshal(pl)
	return string(b), err
}

func AddToPlaylist(playlistID string, trackJSON string) error {
	var t Track
	if err := json.Unmarshal([]byte(trackJSON), &t); err != nil {
		return err
	}

	storeMu.Lock()
	defer storeMu.Unlock()

	for i := range store.Playlists {
		if store.Playlists[i].ID == playlistID {
			for _, existing := range store.Playlists[i].Tracks {
				if existing.ID == t.ID {
					return nil
				}
			}
			store.Playlists[i].Tracks = append(store.Playlists[i].Tracks, t)
			return saveLocked()
		}
	}
	return fmt.Errorf("playlist not found")
}

func DeletePlaylist(playlistID string) error {
	storeMu.Lock()
	defer storeMu.Unlock()

	for i := range store.Playlists {
		if store.Playlists[i].ID == playlistID {
			store.Playlists = append(store.Playlists[:i], store.Playlists[i+1:]...)
			return saveLocked()
		}
	}
	return nil
}
