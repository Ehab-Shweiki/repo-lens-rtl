//! قراءة مجلد فُتح (P6.1): مستودع git يُقرأ README من آخر commit فيه، أو مجلد عادي يُقرأ من القرص.
//! ولا كتابة: لا يُغيَّر المجلد ولا بيانات التطبيق القديم (`%LOCALAPPDATA%\RepoLensRTL`).

use std::path::{Component, Path, PathBuf};
use std::time::Instant;

/// نسخة الملفات في مجلد ليس مستودعاً: القرص نفسه.
pub const WORKTREE: &str = "WORKTREE";

/// أسماء README بترتيب الأفضلية، بلا اعتبار لحالة الأحرف.
const README_NAMES: [&str; 4] = ["readme.md", "readme.markdown", "readme.txt", "readme"];

/// ما يعرضه التطبيق عن المجلد المفتوح.
#[derive(Debug, serde::Serialize)]
#[serde(rename_all = "camelCase")]
pub struct Opened {
    /// معرّف المجلد في عناوين ملفاته (`repo://localhost/<id>/<rev>/<path>`).
    pub id: String,
    pub name: String,
    pub git: bool,
    /// الـ commit الذي قُرئ منه README، أو [WORKTREE].
    pub rev: String,
    pub branch: Option<String>,
    pub summary: Option<String>,
    pub readme: Option<String>,
    pub text: Option<String>,
    pub origin: Option<String>,
    /// وقت القراءة بالملّي ثانية: فتح المستودع وREADME.
    pub read_ms: u64,
    #[serde(skip)]
    pub root: PathBuf,
}

fn readme_rank(name: &str) -> Option<usize> {
    README_NAMES.iter().position(|n| name.eq_ignore_ascii_case(n))
}

/// معرّف ثابت للمجلد من مساره (FNV-1a): لا يتغيّر بين تشغيلين.
pub fn id_of(root: &Path) -> String {
    let mut h: u64 = 0xcbf2_9ce4_8422_2325;
    for b in root.to_string_lossy().bytes() {
        h ^= u64::from(b);
        h = h.wrapping_mul(0x0000_0100_0000_01b3);
    }
    format!("{h:016x}")
}

/// يفتح [path]: مستودع git إن كان فيه `.git` (أو كان مستودعاً مجرداً)، وإلا مجلداً عادياً.
pub fn open(path: &Path) -> Result<Opened, String> {
    let t0 = Instant::now();
    let root = path.canonicalize().map_err(|e| format!("{}: {e}", path.display()))?;
    if !root.is_dir() {
        return Err(format!("not a folder: {}", root.display()));
    }
    let root = plain_path(root);
    let name = root
        .file_name()
        .map(|n| n.to_string_lossy().into_owned())
        .unwrap_or_else(|| root.display().to_string());
    let id = id_of(&root);
    let mut opened = match gix::open(&root) {
        Ok(repo) => from_git(&repo, id, name, root.clone())?,
        Err(_) => from_disk(id, name, root.clone())?,
    };
    opened.read_ms = t0.elapsed().as_millis() as u64;
    Ok(opened)
}

/// ويندوز يعيد من canonicalize مساراً يبدأ بـ `\\?\`: يُعرض ويُحفظ بلا البادئة.
fn plain_path(p: PathBuf) -> PathBuf {
    let s = p.to_string_lossy();
    match s.strip_prefix(r"\\?\") {
        Some(rest) if !rest.starts_with("UNC\\") => PathBuf::from(rest),
        _ => p,
    }
}

fn from_git(repo: &gix::Repository, id: String, name: String, root: PathBuf) -> Result<Opened, String> {
    let branch = repo
        .head_name()
        .ok()
        .flatten()
        .map(|n| n.shorten().to_string());
    let origin = repo
        .find_remote("origin")
        .ok()
        .and_then(|r| r.url(gix::remote::Direction::Fetch).map(|u| u.to_bstring().to_string()));
    // مستودع بلا commit بعد: يُعرض اسمه بلا README
    let head = match repo.head_commit() {
        Ok(c) => c,
        Err(_) => {
            return Ok(Opened { id, name, git: true, rev: String::new(), branch, summary: None, readme: None, text: None, origin, read_ms: 0, root })
        }
    };
    let summary = head.message().ok().map(|m| m.summary().to_string());
    let tree = head.tree().map_err(|e| e.to_string())?;
    let mut best: Option<(usize, String, gix::ObjectId)> = None;
    for entry in tree.iter() {
        let entry = entry.map_err(|e| e.to_string())?;
        if !entry.mode().is_blob() {
            continue;
        }
        let file = entry.filename().to_string();
        if let Some(rank) = readme_rank(&file) {
            if best.as_ref().is_none_or(|b| rank < b.0) {
                best = Some((rank, file, entry.oid().to_owned()));
            }
        }
    }
    let (readme, text) = match best {
        Some((_, file, oid)) => {
            let blob = repo.find_object(oid).map_err(|e| e.to_string())?;
            (Some(file), Some(String::from_utf8_lossy(&blob.data).into_owned()))
        }
        None => (None, None),
    };
    Ok(Opened { id, name, git: true, rev: head.id.to_string(), branch, summary, readme, text, origin, read_ms: 0, root })
}

fn from_disk(id: String, name: String, root: PathBuf) -> Result<Opened, String> {
    let mut best: Option<(usize, String)> = None;
    for entry in std::fs::read_dir(&root).map_err(|e| e.to_string())?.flatten() {
        if !entry.file_type().map(|t| t.is_file()).unwrap_or(false) {
            continue;
        }
        let file = entry.file_name().to_string_lossy().into_owned();
        if let Some(rank) = readme_rank(&file) {
            if best.as_ref().is_none_or(|b| rank < b.0) {
                best = Some((rank, file));
            }
        }
    }
    let text = match &best {
        Some((_, file)) => Some(String::from_utf8_lossy(&std::fs::read(root.join(file)).map_err(|e| e.to_string())?).into_owned()),
        None => None,
    };
    Ok(Opened {
        id,
        name,
        git: false,
        rev: WORKTREE.to_string(),
        branch: None,
        summary: None,
        readme: best.map(|b| b.1),
        text,
        origin: None,
        read_ms: 0,
        root,
    })
}

/// مسار نسبي داخل المستودع، أو خطأ إن خرج منه (`..`، أو مسار مطلق).
pub fn safe_relative(rel: &str) -> Result<PathBuf, String> {
    let p = Path::new(rel);
    let mut out = PathBuf::new();
    for c in p.components() {
        match c {
            Component::Normal(part) => out.push(part),
            Component::CurDir => {}
            _ => return Err(format!("outside the repository: {rel}")),
        }
    }
    if out.as_os_str().is_empty() {
        return Err("empty path".to_string());
    }
    Ok(out)
}

/// ملف [rel] في نسخة [rev] من المجلد [root]: من git، أو من القرص حين تكون النسخة [WORKTREE].
pub fn read(root: &Path, rev: &str, rel: &str) -> Result<Vec<u8>, String> {
    let rel = safe_relative(rel)?;
    if rev == WORKTREE {
        return std::fs::read(root.join(&rel)).map_err(|e| e.to_string());
    }
    let repo = gix::open(root).map_err(|e| e.to_string())?;
    let id = gix::ObjectId::from_hex(rev.as_bytes()).map_err(|e| e.to_string())?;
    let commit = repo.find_commit(id).map_err(|e| e.to_string())?;
    let tree = commit.tree().map_err(|e| e.to_string())?;
    let entry = tree
        .lookup_entry_by_path(&rel)
        .map_err(|e| e.to_string())?
        .ok_or_else(|| format!("not in {rev}: {}", rel.display()))?;
    let object = entry.object().map_err(|e| e.to_string())?;
    Ok(object.data.clone())
}

/// نوع الملف من امتداده، لما يطلبه العارض (الصور أولاً).
pub fn mime(path: &str) -> &'static str {
    let ext = path.rsplit('.').next().unwrap_or("").to_ascii_lowercase();
    match ext.as_str() {
        "png" => "image/png",
        "jpg" | "jpeg" => "image/jpeg",
        "gif" => "image/gif",
        "webp" => "image/webp",
        "svg" => "image/svg+xml",
        "bmp" => "image/bmp",
        "ico" => "image/x-icon",
        "avif" => "image/avif",
        "md" | "markdown" | "txt" | "csv" | "json" | "yml" | "yaml" | "toml" => "text/plain; charset=utf-8",
        _ => "application/octet-stream",
    }
}

/// يفك ترميز `%XX` في جزء من العنوان (encodeURIComponent في العارض).
pub fn percent_decode(s: &str) -> String {
    let bytes = s.as_bytes();
    let mut out = Vec::with_capacity(bytes.len());
    let mut i = 0;
    while i < bytes.len() {
        if bytes[i] == b'%' && i + 2 < bytes.len() {
            if let (Some(h), Some(l)) = (hex(bytes[i + 1]), hex(bytes[i + 2])) {
                out.push(h * 16 + l);
                i += 3;
                continue;
            }
        }
        out.push(bytes[i]);
        i += 1;
    }
    String::from_utf8_lossy(&out).into_owned()
}

fn hex(b: u8) -> Option<u8> {
    match b {
        b'0'..=b'9' => Some(b - b'0'),
        b'a'..=b'f' => Some(b - b'a' + 10),
        b'A'..=b'F' => Some(b - b'A' + 10),
        _ => None,
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::process::Command;

    fn temp(name: &str) -> PathBuf {
        let dir = std::env::temp_dir().join(format!("repo-lens-{name}-{}", std::process::id()));
        let _ = std::fs::remove_dir_all(&dir);
        std::fs::create_dir_all(&dir).unwrap();
        dir
    }

    fn git(dir: &Path, args: &[&str]) {
        let ok = Command::new("git")
            .args(["-c", "user.name=t", "-c", "user.email=t@example.invalid", "-c", "commit.gpgsign=false"])
            .args(args)
            .current_dir(dir)
            .status()
            .unwrap()
            .success();
        assert!(ok, "git {args:?}");
    }

    #[test]
    fn reads_the_readme_at_head_not_the_disk() {
        let dir = temp("git");
        git(&dir, &["init", "-q", "-b", "main"]);
        std::fs::create_dir_all(dir.join("docs")).unwrap();
        std::fs::write(dir.join("README.md"), "# مرحبا\n\n![x](docs/a.png)\n").unwrap();
        std::fs::write(dir.join("docs/a.png"), [0x89, b'P', b'N', b'G']).unwrap();
        git(&dir, &["add", "."]);
        git(&dir, &["commit", "-q", "-m", "أول نسخة"]);
        // ما لم يُحفظ في commit لا يُعرض
        std::fs::write(dir.join("README.md"), "# changed on disk\n").unwrap();
        let o = open(&dir).unwrap();
        assert!(o.git);
        assert_eq!(o.readme.as_deref(), Some("README.md"));
        assert_eq!(o.text.as_deref(), Some("# مرحبا\n\n![x](docs/a.png)\n"));
        assert_eq!(o.branch.as_deref(), Some("main"));
        assert_eq!(o.summary.as_deref(), Some("أول نسخة"));
        assert_eq!(o.rev.len(), 40);
        assert_eq!(read(&o.root, &o.rev, "docs/a.png").unwrap(), vec![0x89, b'P', b'N', b'G']);
        assert!(read(&o.root, &o.rev, "docs/missing.png").is_err());
        assert!(read(&o.root, &o.rev, "../outside").is_err());
        let _ = std::fs::remove_dir_all(&dir);
    }

    #[test]
    fn a_plain_folder_is_read_from_the_disk() {
        let dir = temp("plain");
        std::fs::write(dir.join("readme.markdown"), "second").unwrap();
        std::fs::write(dir.join("ReadMe.md"), "first").unwrap();
        let o = open(&dir).unwrap();
        assert!(!o.git);
        assert_eq!(o.rev, WORKTREE);
        assert_eq!(o.readme.as_deref(), Some("ReadMe.md"));
        assert_eq!(o.text.as_deref(), Some("first"));
        assert_eq!(read(&o.root, WORKTREE, "readme.markdown").unwrap(), b"second");
        assert!(read(&o.root, WORKTREE, "/etc/passwd").is_err());
        let _ = std::fs::remove_dir_all(&dir);
    }

    #[test]
    fn an_empty_repository_has_no_readme() {
        let dir = temp("empty");
        git(&dir, &["init", "-q"]);
        let o = open(&dir).unwrap();
        assert!(o.git);
        assert!(o.readme.is_none() && o.text.is_none());
        let _ = std::fs::remove_dir_all(&dir);
    }

    #[test]
    fn helpers() {
        assert_eq!(percent_decode("docs%2F%D8%B5%D9%88%D8%B1%D8%A9.png"), "docs/صورة.png");
        assert_eq!(percent_decode("a%2"), "a%2");
        assert_eq!(percent_decode("100%"), "100%");
        assert_eq!(mime("docs/A.PNG"), "image/png");
        assert_eq!(mime("x.svg"), "image/svg+xml");
        assert_eq!(id_of(Path::new("/a")), id_of(Path::new("/a")));
        assert_ne!(id_of(Path::new("/a")), id_of(Path::new("/b")));
        assert!(safe_relative("a/./b").is_ok());
        assert!(safe_relative("a/../../b").is_err());
        assert!(safe_relative("").is_err());
    }
}
