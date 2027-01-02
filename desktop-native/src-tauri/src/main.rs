// بلا نافذة طرفية في ويندوز، كأي تطبيق بواجهة؛ الفحص الآلي يكتب نتيجته في ملف (--smoke)
#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

fn main() {
    repo_lens_rtl::mark_start();
    repo_lens_rtl::run();
}
