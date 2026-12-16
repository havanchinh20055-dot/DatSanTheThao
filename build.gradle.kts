// File build gốc: chỉ khai báo plugin, từng module tự áp dụng.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.google.services) apply false
}
