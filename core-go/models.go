package auracore

type Track struct {
	ID           string `json:"id"`
	Title        string `json:"title"`
	Artist       string `json:"artist"`
	DurationText string `json:"durationText"`
	DurationSec  int64  `json:"durationSec"`
	ThumbnailURL string `json:"thumbnailUrl"`
	IsLocal      bool   `json:"isLocal"`
	LocalURI     string `json:"localUri,omitempty"`
}

type AudioStream struct {
	VideoID      string `json:"videoId"`
	Title        string `json:"title"`
	Artist       string `json:"artist"`
	ThumbnailURL string `json:"thumbnailUrl"`
	StreamURL    string `json:"streamUrl"`
	ProxyURL     string `json:"proxyUrl,omitempty"`
	MimeType     string `json:"mimeType"`
	Bitrate      int64  `json:"bitrate"`
	DurationSec  int64  `json:"durationSec"`
	UserAgent    string `json:"userAgent"`
}

type Playlist struct {
	ID        string  `json:"id"`
	Name      string  `json:"name"`
	CreatedAt int64   `json:"createdAt"`
	Tracks    []Track `json:"tracks"`
}

type HomeFeed struct {
	Featured []Track `json:"featured"`
	Chill    []Track `json:"chill"`
	Trending []Track `json:"trending"`
}
