// Ported from heast-music backend (GPL-3.0, liriqo module), adapted for PlaceMusic.
// Parses aggregated multi-provider lyrics payloads and selects the best source.
use serde_json::{json, Value};

const RANKS: [&str; 8] = [
    "apple_music_liriqo",
    "musixmatch",
    "unison_community",
    "netease",
    "kugou_legato",
    "qq_portato",
    "lrclib",
    "ytm_line",
];

fn is_junk_or_credit_line(text: &str) -> bool {
    let t = text.trim().to_lowercase();
    if t.is_empty() {
        return true;
    }
    const CREDITS: [&str; 9] = [
        "lyrics provided",
        "lyrics by",
        "music by",
        "written by",
        "produced by",
        "composer",
        "songwriter",
        "provider:",
        "source:",
    ];
    if CREDITS.iter().any(|c| t.starts_with(c)) {
        return true;
    }
    if t.starts_with('[') && t.ends_with(']') && (t.contains(':') || t.contains('\u{2460}') || t.contains('\u{2461}')) {
        return true;
    }
    false
}

fn sanitize_text(raw: &str) -> Option<String> {
    let cleaned = raw.trim();
    if cleaned.is_empty() {
        return None;
    }
    if is_junk_or_credit_line(cleaned) {
        return None;
    }
    Some(cleaned.to_string())
}

fn parse_words(item: &Value) -> Value {
    let mut out: Vec<Value> = Vec::new();
    if let Some(words) = item.get("words").and_then(|w| w.as_array()) {
        for w in words {
            let text = w.get("text").and_then(|t| t.as_str()).unwrap_or("").trim();
            if text.is_empty() {
                continue;
            }
            let start = w.get("start").and_then(|s| s.as_i64()).unwrap_or(-1);
            let end = w.get("end").and_then(|e| e.as_i64()).unwrap_or(-1);
            if start < 0 {
                continue;
            }
            out.push(json!([text, start, if end > start { end } else { start }]));
        }
    }
    Value::Array(out)
}

fn build_line(time_ms: i64, end_ms: Option<i64>, text: String, words: Value) -> Value {
    let mut line = json!({
        "time_ms": time_ms.max(0),
        "text": text,
    });
    if let Some(e) = end_ms {
        if e > time_ms {
            line["end_time_ms"] = json!(e);
        }
    }
    if let Value::Array(ref arr) = words {
        if !arr.is_empty() {
            line["words"] = words;
        }
    }
    line
}

fn parse_timed_items(timed: &Value, duration_ms: i64) -> Vec<Value> {
    let mut items: Vec<Value> = Vec::new();
    if let Value::Array(list) = timed {
        for line in list {
            if line.get("isInstrumental").and_then(|b| b.as_bool()).unwrap_or(false)
                || line.get("isCue").and_then(|b| b.as_bool()).unwrap_or(false)
            {
                continue;
            }
            let raw_text = line.get("text").and_then(|t| t.as_str()).unwrap_or("").trim();
            let clean_text = match sanitize_text(raw_text) {
                Some(t) => t,
                None => continue,
            };
            let start = line.get("start").and_then(|s| s.as_i64()).unwrap_or(-1);
            let end = line.get("end").and_then(|e| e.as_i64()).unwrap_or(-1);
            if start < 0 || end <= start {
                continue;
            }
            if duration_ms > 0 && start > duration_ms + 10_000 {
                continue;
            }
            items.push(build_line(start, Some(end), clean_text, parse_words(line)));
        }
    }
    items.sort_by_key(|l| l.get("time_ms").and_then(|t| t.as_i64()).unwrap_or(0));
    items
}

fn parse_lrc(lrc: &str, duration_ms: i64) -> Vec<Value> {
    let mut items: Vec<Value> = Vec::new();
    for raw_line in lrc.lines() {
        let trimmed = raw_line.trim();
        let Some(close) = trimmed.find(']') else {
            continue;
        };
        if close == 0 || !trimmed.starts_with('[') {
            continue;
        }
        let tag = &trimmed[1..close];
        let mut parts = tag.splitn(2, ':');
        let Ok(min) = parts.next().unwrap_or("").parse::<i64>() else {
            continue;
        };
        let sec_str = parts.next().unwrap_or("");
        let sec_parts: Vec<&str> = sec_str.split('.').collect();
        let Ok(sec) = sec_parts[0].parse::<i64>() else {
            continue;
        };
        let millis = sec_parts
            .get(1)
            .and_then(|f| {
                let padded = format!("{:0<3}", f);
                padded[..3].parse::<i64>().ok()
            })
            .unwrap_or(0);
        let time_ms = min * 60_000 + sec * 1000 + millis;
        let raw_text = trimmed[close + 1..].trim();
        let clean_text = match sanitize_text(raw_text) {
            Some(t) => t,
            None => continue,
        };
        if duration_ms > 0 && time_ms > duration_ms + 10_000 {
            continue;
        }
        items.push(build_line(time_ms, None, clean_text, Value::Array(vec![])));
    }
    items.sort_by_key(|l| l.get("time_ms").and_then(|t| t.as_i64()).unwrap_or(0));
    items
}

fn parse_plain(plain: &str) -> Vec<Value> {
    let mut items: Vec<Value> = Vec::new();
    for line in plain.lines() {
        if let Some(t) = sanitize_text(line) {
            items.push(build_line(0, None, t, Value::Array(vec![])));
        }
    }
    items
}

pub struct LyricSelection {
    pub provider: String,
    pub is_synced: bool,
    pub lines: Vec<Value>,
}

pub fn parse_lyra_response(raw_json: &str, duration_ms: i64) -> Option<LyricSelection> {
    let root: Value = serde_json::from_str(raw_json).ok()?;
    let tracks = root.get("tracks")?.as_array()?;
    if tracks.is_empty() {
        return None;
    }

    let mut best_score = -1i32;
    let mut best = LyricSelection {
        provider: "lyra".to_string(),
        is_synced: true,
        lines: Vec::new(),
    };

    for t in tracks {
        let provider = t
            .get("provider")
            .and_then(|p| p.as_str())
            .unwrap_or("lyra")
            .to_string();
        let p_rank = RANKS
            .iter()
            .position(|r| *r == provider)
            .map(|i| i as i32)
            .unwrap_or(99);
        let sync_level = t
            .get("syncLevel")
            .and_then(|s| s.as_str())
            .unwrap_or("line");
        let word_level = sync_level == "syllable" || sync_level == "word";

        if let Some(timed) = t.get("timed") {
            let items = parse_timed_items(timed, duration_ms);
            if !items.is_empty() {
                let score = if word_level { 1000 - p_rank } else { 500 - p_rank };
                if score > best_score {
                    best_score = score;
                    best = LyricSelection {
                        provider,
                        is_synced: true,
                        lines: items,
                    };
                }
                continue;
            }
        }

        if let Some(lrc) = t.get("lrc").and_then(|l| l.as_str()) {
            if !lrc.trim().is_empty() {
                let items = parse_lrc(lrc, duration_ms);
                if !items.is_empty() {
                    let score = 300 - p_rank;
                    if score > best_score {
                        best_score = score;
                        best = LyricSelection {
                            provider,
                            is_synced: true,
                            lines: items,
                        };
                    }
                    continue;
                }
            }
        }

        if let Some(plain) = t.get("plain").and_then(|p| p.as_str()) {
            if !plain.trim().is_empty() {
                let items = parse_plain(plain);
                if !items.is_empty() {
                    let score = 100 - p_rank;
                    if score > best_score {
                        best_score = score;
                        best = LyricSelection {
                            provider,
                            is_synced: false,
                            lines: items,
                        };
                    }
                }
            }
        }
    }

    if best.lines.is_empty() {
        None
    } else {
        Some(best)
    }
}

/// Packs a parsed selection into a compact wire format for JNI transfer:
/// line 1: is_synced(0|1) \u{1F} provider
/// line n: timeMs \u{1F} endMs(empty allowed) \u{1F} text [\u{1F} words-json]
pub fn pack_lyrics(sel: &LyricSelection) -> String {
    let mut out = String::new();
    out.push_str(if sel.is_synced { "1" } else { "0" });
    out.push('\u{1F}');
    out.push_str(&sel.provider);
    out.push('\n');

    for line in &sel.lines {
        let time = line.get("time_ms").and_then(|t| t.as_i64()).unwrap_or(0);
        let end = line.get("end_time_ms").and_then(|t| t.as_i64());
        let text = line.get("text").and_then(|t| t.as_str()).unwrap_or("");
        out.push_str(&time.to_string());
        out.push('\u{1F}');
        if let Some(e) = end {
            out.push_str(&e.to_string());
        }
        out.push('\u{1F}');
        out.push_str(&text.replace('\n', " ").replace('\u{1F}', " "));
        if let Some(words) = line.get("words").and_then(|w| w.as_array()) {
            if !words.is_empty() {
                out.push('\u{1F}');
                out.push_str(
                    &serde_json::to_string(words).unwrap_or_default().replace(' ', ""),
                );
            }
        }
        out.push('\n');
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_parse_selects_best_provider() {
        let raw = r#"{"tracks":[
            {"provider":"lrclib","syncLevel":"line","lrc":"[00:01.00] Hello\\n[00:03.00] World"},
            {"provider":"musixmatch","syncLevel":"word","timed":[
                {"text":"Bergema","start":1000,"end":2000,"words":[{"text":"Ber","start":1000,"end":1500},{"text":"gema","start":1500,"end":2000}]}
            ]}
        ]}"#;
        let sel = parse_lyra_response(raw, 200_000).unwrap();
        assert_eq!(sel.provider, "musixmatch");
        assert!(sel.is_synced);
        let packed = pack_lyrics(&sel);
        assert!(packed.starts_with("1\u{1F}musixmatch"));
        assert!(packed.contains("Bergema"));
    }
}
