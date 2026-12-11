# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
-renamesourcefileattribute SourceFile

# Gson models are serialized to/from JSON using their field names. R8 must not
# rename or strip them, otherwise the existing upload endpoints would receive
# different keys and the saved configuration could not be read back.
-keep class pr.youtube.Utils.AppTools$AppData { *; }
-keep class pr.youtube.Utils.AppRequest$** { *; }
-keepclassmembers class pr.youtube.Utils.AppTools$AppData { <fields>; }
-keepclassmembers class pr.youtube.Utils.AppRequest$** { <fields>; }