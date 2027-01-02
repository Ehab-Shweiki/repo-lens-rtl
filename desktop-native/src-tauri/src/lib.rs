//! RepoLens RTL على ويندوز بـ Tauri 2 (ADR-0018، P6.1): نافذة WebView2 فيها واجهة TypeScript (`ui/`)
//! والعارض نفسه الذي يعرض به أندرويد (`web/`). هنا ما وراءها: فتح مجلد، وقراءة ملفاته من git، والفحص الآلي.

mod repo;

use std::collections::HashMap;
use std::path::PathBuf;
use std::sync::{Mutex, OnceLock};
use std::time::{Duration, Instant};

use tauri::http::{header, Response, StatusCode};
use tauri::{AppHandle, Manager, State, WebviewUrl, WebviewWindowBuilder};

static START: OnceLock<Instant> = OnceLock::new();

/// بداية التشغيل، لقياس الوقت إلى أول ملف مرسوم.
pub fn mark_start() {
    START.get_or_init(Instant::now);
}

fn elapsed() -> u64 {
    START.get().map(|s| s.elapsed().as_millis() as u64).unwrap_or(0)
}

/// أصل عناوين ملفات المستودعات في العارض: WebView2 يعرض البروتوكول الخاص عنوانَ http.
#[cfg(windows)]
const REPO_ORIGIN: &str = "http://repo.localhost";
#[cfg(not(windows))]
const REPO_ORIGIN: &str = "repo://localhost";

/// ما تمرّره wry إلى WebView2 إن لم يُمرَّر غيره؛ يُعاد مع سجلّ الشبكة لأن تمرير غيره يلغيه.
#[cfg(windows)]
const WEBVIEW2_ARGS: &str = "--disable-features=msWebOOUI,msPdfOOUI,msSmartScreenProtection";

/// المجلدات المفتوحة: معرّف كل مجلد إلى مساره، لعناوين ملفاته.
#[derive(Default)]
struct Repos(Mutex<HashMap<String, PathBuf>>);

/// الفحص الآلي: `--smoke <folder> <out> [--hold <ms>] [--net-log <file>]`.
#[derive(Clone, Debug, Default, PartialEq, serde::Serialize)]
#[serde(rename_all = "camelCase")]
pub struct Smoke {
    pub folder: String,
    pub out: String,
    pub hold_ms: u64,
    pub net_log: Option<String>,
}

struct SmokeState(Option<Smoke>);

/// يقرأ [Smoke] من معاملات سطر الأوامر، أو None إن لم يُطلب الفحص.
pub fn smoke_from(args: &[String]) -> Option<Smoke> {
    let at = args.iter().position(|a| a == "--smoke")?;
    let folder = args.get(at + 1)?.clone();
    let out = args.get(at + 2)?.clone();
    let value = |name: &str| args.iter().position(|a| a == name).and_then(|i| args.get(i + 1)).cloned();
    Some(Smoke {
        folder,
        out,
        hold_ms: value("--hold").and_then(|v| v.parse().ok()).unwrap_or(0),
        net_log: value("--net-log"),
    })
}

#[derive(serde::Serialize)]
#[serde(rename_all = "camelCase")]
struct OpenedView {
    #[serde(flatten)]
    opened: repo::Opened,
    raw_base: String,
}

#[tauri::command]
fn open_folder(path: String, repos: State<'_, Repos>) -> Result<OpenedView, String> {
    let opened = repo::open(std::path::Path::new(&path))?;
    repos.0.lock().unwrap().insert(opened.id.clone(), opened.root.clone());
    let raw_base = format!("{REPO_ORIGIN}/{}", opened.id);
    Ok(OpenedView { opened, raw_base })
}

#[tauri::command]
fn smoke_args(smoke: State<'_, SmokeState>) -> Option<Smoke> {
    smoke.0.clone()
}

#[tauri::command]
fn elapsed_ms() -> u64 {
    elapsed()
}

/// نتيجة الفحص: تُكتب في ملفها (كاملةً، باسم مؤقت ثم يُعاد تسميته)، ثم يُغلق التطبيق بعد [Smoke::hold_ms]
/// ليُقاس ما يأخذه من الذاكرة وتُلتقط صورته.
#[tauri::command]
fn smoke_done(app: AppHandle, smoke: State<'_, SmokeState>, report: String) -> Result<(), String> {
    let s = smoke.0.clone().ok_or("not a smoke run")?;
    let tmp = format!("{}.part", s.out);
    std::fs::write(&tmp, format!("{report}\n")).map_err(|e| e.to_string())?;
    std::fs::rename(&tmp, &s.out).map_err(|e| e.to_string())?;
    println!("SMOKE {report}");
    std::thread::spawn(move || {
        std::thread::sleep(Duration::from_millis(s.hold_ms));
        app.exit(0);
    });
    Ok(())
}

/// `repo://localhost/<id>/<rev>/<path>`: ملف من مجلد مفتوح، لصور README وما يطلبه العارض.
fn serve(repos: &HashMap<String, PathBuf>, path: &str) -> Response<Vec<u8>> {
    let mut parts = path.trim_start_matches('/').splitn(3, '/');
    let (Some(id), Some(rev), Some(rel)) = (parts.next(), parts.next(), parts.next()) else {
        return status(StatusCode::BAD_REQUEST, "expected /<id>/<rev>/<path>");
    };
    let Some(root) = repos.get(id) else {
        return status(StatusCode::NOT_FOUND, "no such folder");
    };
    let rel = rel
        .split('/')
        .map(repo::percent_decode)
        .collect::<Vec<_>>()
        .join("/");
    match repo::read(root, &repo::percent_decode(rev), &rel) {
        Ok(bytes) => Response::builder()
            .status(StatusCode::OK)
            .header(header::CONTENT_TYPE, repo::mime(&rel))
            .header(header::ACCESS_CONTROL_ALLOW_ORIGIN, "*")
            .body(bytes)
            .unwrap(),
        Err(e) => status(StatusCode::NOT_FOUND, &e),
    }
}

fn status(code: StatusCode, text: &str) -> Response<Vec<u8>> {
    Response::builder()
        .status(code)
        .header(header::CONTENT_TYPE, "text/plain; charset=utf-8")
        .header(header::ACCESS_CONTROL_ALLOW_ORIGIN, "*")
        .body(text.as_bytes().to_vec())
        .unwrap()
}

pub fn run() {
    let args: Vec<String> = std::env::args().collect();
    let smoke = smoke_from(&args);
    let window_smoke = smoke.clone();
    tauri::Builder::default()
        .plugin(tauri_plugin_dialog::init())
        .manage(Repos::default())
        .manage(SmokeState(smoke.clone()))
        .register_asynchronous_uri_scheme_protocol("repo", |ctx, request, responder| {
            let repos = ctx.app_handle().state::<Repos>().0.lock().unwrap().clone();
            let path = request.uri().path().to_string();
            std::thread::spawn(move || responder.respond(serve(&repos, &path)));
        })
        .invoke_handler(tauri::generate_handler![open_folder, smoke_args, elapsed_ms, smoke_done])
        .setup(move |app| {
            let mut window = WebviewWindowBuilder::new(app, "main", WebviewUrl::App("index.html".into()))
                .title("RepoLens RTL")
                .inner_size(1200.0, 820.0)
                .min_inner_size(520.0, 360.0);
            if let Some(s) = &window_smoke {
                // بيانات WebView2 منفصلة لكل فحص: كأول تشغيل، ولا تختلط معاملاته بمعاملات تشغيل المستخدم
                window = window.data_directory(PathBuf::from(format!("{}.webview", s.out)));
                #[cfg(windows)]
                if let Some(log) = &s.net_log {
                    window = window.additional_browser_args(&format!("{WEBVIEW2_ARGS} --log-net-log={log}"));
                }
                // فحص لا ينتهي في دقيقتين فاشل: لا يبقى التطبيق مفتوحاً في CI
                let handle = app.handle().clone();
                std::thread::spawn(move || {
                    std::thread::sleep(Duration::from_secs(120));
                    eprintln!("SMOKE timeout");
                    handle.exit(2);
                });
            }
            window.build()?;
            Ok(())
        })
        .run(tauri::generate_context!())
        .expect("error while running RepoLens RTL");
}

#[cfg(test)]
mod tests {
    use super::*;

    fn args(s: &str) -> Vec<String> {
        s.split(' ').map(String::from).collect()
    }

    #[test]
    fn smoke_arguments() {
        assert_eq!(smoke_from(&args("app")), None);
        assert_eq!(smoke_from(&args("app --smoke only")), None);
        assert_eq!(
            smoke_from(&args("app --smoke C:\\r out.json --hold 4000 --net-log n.json")),
            Some(Smoke { folder: "C:\\r".into(), out: "out.json".into(), hold_ms: 4000, net_log: Some("n.json".into()) })
        );
        assert_eq!(smoke_from(&args("app --smoke r o")).unwrap().hold_ms, 0);
    }

    #[test]
    fn serves_files_of_an_opened_folder_only() {
        let dir = std::env::temp_dir().join(format!("repo-lens-serve-{}", std::process::id()));
        std::fs::create_dir_all(dir.join("صور")).unwrap();
        std::fs::write(dir.join("صور/a.svg"), "<svg/>").unwrap();
        let mut repos = HashMap::new();
        repos.insert("f1".to_string(), dir.clone());
        let ok = serve(&repos, "/f1/WORKTREE/%D8%B5%D9%88%D8%B1/a.svg");
        assert_eq!(ok.status(), StatusCode::OK);
        assert_eq!(ok.headers()[header::CONTENT_TYPE], "image/svg+xml");
        assert_eq!(ok.body(), b"<svg/>");
        assert_eq!(serve(&repos, "/f2/WORKTREE/a.svg").status(), StatusCode::NOT_FOUND);
        assert_eq!(serve(&repos, "/f1/WORKTREE/..%2F..%2Fetc%2Fpasswd").status(), StatusCode::NOT_FOUND);
        assert_eq!(serve(&repos, "/f1").status(), StatusCode::BAD_REQUEST);
        let _ = std::fs::remove_dir_all(&dir);
    }
}
