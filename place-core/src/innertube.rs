// Ported from heast-music backend (GPL-3.0), adapted for PlaceMusic.
// Parsers for YouTube Music internal API JSON payloads.
use serde::{Deserialize, Serialize};
use serde_json::Value;

#[derive(Serialize, Deserialize, Clone, Debug)]
pub struct Track {
    pub id: String,
    pub title: String,
    pub artist: String,
    pub url: String,
    #[serde(rename = "thumbnailUrl")]
    pub thumbnail_url: String,
    #[serde(rename = "durationSeconds")]
    pub duration_seconds: i64,
}

fn collect_values(v: &Value, key: &str, out: &mut Vec<Value>) {
    match v {
        Value::Object(map) => {
            for (k, val) in map {
                if k == key {
                    out.push(val.clone());
                }
                collect_values(val, key, out);
            }
        }
        Value::Array(arr) => {
            for val in arr {
                collect_values(val, key, out);
            }
        }
        _ => {}
    }
}

fn find_all(v: &Value, key: &str) -> Vec<Value> {
    let mut out = Vec::new();
    collect_values(v, key, &mut out);
    out
}

fn runs_text(v: &Value) -> String {
    let mut texts = find_all(v, "runs");
    if texts.is_empty() {
        return String::new();
    }
    let first = texts.remove(0);
    let mut result = String::new();
    if let Value::Array(items) = first {
        for item in items {
            if let Some(t) = item.get("text").and_then(|t| t.as_str()) {
                result.push_str(t);
            }
        }
    }
    result.trim().to_string()
}

fn parse_duration(text: &str) -> i64 {
    let parts: Vec<i64> = text
        .split(':')
        .filter_map(|p| p.trim().parse::<i64>().ok())
        .collect();
    match parts.len() {
        3 => parts[0] * 3600 + parts[1] * 60 + parts[2],
        2 => parts[0] * 60 + parts[1],
        _ => 0,
    }
}

fn best_thumbnail(item: &Value) -> String {
    let thumbs = find_all(item, "thumbnails");
    for container in thumbs {
        if let Value::Array(list) = &container {
            if let Some(last) = list.last() {
                if let Some(url) = last.get("url").and_then(|u| u.as_str()) {
                    if !url.is_empty() {
                        return url.to_string();
                    }
                }
            }
        }
    }
    String::new()
}

/// Extracts the first watchEndpoint.videoId inside a JSON subtree.
fn extract_video_id(item: &Value) -> Option<String> {
    let ids = find_all(item, "watchEndpoint");
    for we in ids {
        if let Some(id) = we.get("videoId").and_then(|v| v.as_str()) {
            if !id.is_empty() {
                return Some(id.to_string());
            }
        }
    }
    None
}

fn parse_item(item: &Value) -> Option<Track> {
    let id = extract_video_id(item)?;
    let title = runs_text(
        item.get("flexColumns")
            .and_then(|c| c.get(0))
            .unwrap_or(item),
    );
    let artist = if let Some(cols) = item.get("flexColumns") {
        let mut idx = 1;
        let mut found = String::new();
        while let Some(col) = cols.get(idx) {
            let t = runs_text(col);
            if !t.is_empty() {
                found = t;
                break;
            }
            idx += 1;
        }
        found
    } else {
        runs_text(item)
    };
    if title.is_empty() {
        return None;
    }
    let duration = {
        let mut secs = 0i64;
        for d in find_all(item, "durationText") {
            let t = runs_text(&d);
            let parsed = parse_duration(&t);
            if parsed > 0 {
                secs = parsed;
                break;
            }
        }
        if secs == 0 {
            let mut found = 0i64;
            for d in find_all(item, "longDurationText") {
                let parsed = parse_duration(&runs_text(&d));
                if parsed > 0 {
                    found = parsed;
                    break;
                }
            }
            secs = found;
        }
        secs
    };
    Some(Track {
        url: format!("https://www.youtube.com/watch?v={}", id),
        id,
        title,
        artist: if artist.is_empty() {
            "Unknown Artist".to_string()
        } else {
            artist
        },
        thumbnail_url: best_thumbnail(item),
        duration_seconds: duration,
    })
}

fn dedupe(tracks: Vec<Track>) -> Vec<Track> {
    let mut seen = std::collections::HashSet::new();
    let mut out = Vec::with_capacity(tracks.len());
    for t in tracks {
        if seen.insert(t.id.clone()) {
            out.push(t);
        }
    }
    out
}

/// Parses YouTube Music search results (musicResponsiveListItemRenderer entries).
pub fn parse_ytm_search(raw_json: &str) -> Vec<Track> {
    let parsed: Value = match serde_json::from_str(raw_json) {
        Ok(v) => v,
        Err(_) => return Vec::new(),
    };
    let mut items = find_all(&parsed, "musicResponsiveListItemRenderer");
    if items.is_empty() {
        items = find_all(&parsed, "playlistPanelVideoRenderer");
    }
    let tracks: Vec<Track> = items.iter().filter_map(parse_item).collect();
    dedupe(tracks).into_iter().take(60).collect()
}

/// Parses YouTube Music Automix / radio queue (playlistPanelVideoRenderer entries),
/// dropping the currently playing video so it is not duplicated in the queue.
pub fn parse_automix_radio(raw_json: &str, current_video_id: &str) -> Vec<Track> {
    let parsed: Value = match serde_json::from_str(raw_json) {
        Ok(v) => v,
        Err(_) => return Vec::new(),
    };
    let mut items = find_all(&parsed, "playlistPanelVideoRenderer");
    if items.is_empty() {
        items = find_all(&parsed, "musicResponsiveListItemRenderer");
    }
    let tracks: Vec<Track> = items
        .iter()
        .filter_map(parse_item)
        .filter(|t| t.id != current_video_id)
        .collect();
    dedupe(tracks).into_iter().take(50).collect()
}

/// Packs tracks into a compact line format (\u{1F} separated) for fast JNI transfer.
pub fn pack_tracks(tracks: &[Track]) -> String {
    let mut out = String::new();
    for t in tracks {
        out.push_str(&t.id);
        out.push('\u{1F}');
        out.push_str(&t.title.replace('\n', " ").replace('\u{1F}', " "));
        out.push('\u{1F}');
        out.push_str(&t.artist.replace('\n', " ").replace('\u{1F}', " "));
        out.push('\u{1F}');
        out.push_str(&t.url.replace('\u{1F}', " "));
        out.push('\u{1F}');
        out.push_str(&t.thumbnail_url.replace('\u{1F}', " "));
        out.push('\u{1F}');
        out.push_str(&t.duration_seconds.to_string());
        out.push('\n');
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_pack_roundtrip_shape() {
        let tracks = vec![Track {
            id: "abc".into(),
            title: "Song".into(),
            artist: "Artist".into(),
            url: "https://youtu.be/abc".into(),
            thumbnail_url: "https://img".into(),
            duration_seconds: 200,
        }];
        let packed = pack_tracks(&tracks);
        let cols: Vec<&str> = packed.trim_end().split('\u{1F}').collect();
        assert_eq!(cols.len(), 6);
        assert_eq!(cols[0], "abc");
    }
}
