# Keep R8 defaults from AndroidX/Retrofit. Add app-specific rules only when a
# real release build proves they are needed. Do not disable minification here.

# TurnstileSolver attaches an anonymous @JavascriptInterface bridge to WebView.
-keepattributes JavascriptInterface,Annotation
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

