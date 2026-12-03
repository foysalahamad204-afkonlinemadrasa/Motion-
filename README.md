# অটোমেশন বাংলা (Automation Bangla)

কোড, AI স্ক্রিপ্ট ও প্রিভিউ এডিটিং ভিত্তিক বাংলা মোশন-গ্রাফিক্স Android স্টুডিও।

---

## GitHub Actions দিয়ে APK তৈরি ও ফোনে ইনস্টল করার নিয়ম

এই প্রজেক্টে `.github/workflows/android-apk.yml` যুক্ত করা আছে, যা কোড GitHub-এ পুশ করলেই স্বয়ংক্রিয়ভাবে ইউনিট টেস্ট চালিয়ে ইনস্টলযোগ্য Android APK তৈরি করে।

### ১. GitHub-এ পুশ করুন

```bash
git init
git add .
git commit -m "Initial Automation Bangla Android project"
git branch -M main
git remote add origin https://github.com/<আপনার-ইউজারনেম>/<রিপোজিটরির-নাম>.git
git push -u origin main
```

> **নোট:** `debug.keystore` ফাইলটি নিরাপত্তার জন্য `.gitignore`-এ রয়েছে, তবে `debug.keystore.base64` রিপোজিটরিতে থাকায় GitHub Actions বিল্ডের সময় স্বয়ংক্রিয়ভাবে কীস্টোর ডিকোড করে APK সাইন করে নেয়।

---

### ২. Actions থেকে APK ডাউনলোড ও ইনস্টল করুন

1. আপনার GitHub রিপোজিটরির **Actions** ট্যাবে যান।
2. **Build & Package Android APK** ওয়ার্কফ্লো-র সর্বশেষ সবুজ (`✓`) রানে ক্লিক করুন (অথবা **Run workflow** বাটন চেপে ম্যানুয়ালি চালান)।
3. পেজের নিচে **Artifacts** সেকশন থেকে **`AutomationBangla-APK`** ডাউনলোড করুন।
4. ডাউনলোড হওয়া `.zip` ফাইলটি আনজিপ (Extract) করলে ভেতরে **`AutomationBangla-debug.apk`** পাবেন।
5. Android ফোনে `AutomationBangla-debug.apk` ফাইলটিতে ট্যাপ করে ইনস্টল করুন।

---

### ৩. সরাসরি `.apk` ডাউনলোড লিংক পেতে (Release Tag)

আপনি চাইলে আনজিপ করা ছাড়াই সরাসরি `.apk` ডাউনলোড করার জন্য Git ট্যাগ পুশ করতে পারেন:

```bash
git tag v1.0.0
git push origin v1.0.0
```

ট্যাগ পুশ করলে GitHub-এর **Releases** সেকশনে সরাসরি `AutomationBangla-debug.apk` ডাউনলোডের জন্য যুক্ত হয়ে যাবে।

---

### ৪. ঐচ্ছিক: নিজস্ব Release Keystore দিয়ে সাইন করা APK তৈরি

GitHub Repository Settings → **Secrets and variables → Actions** থেকে নিচের ভেরিয়েবল ও সিক্রেট যোগ করলে Release APK-ও তৈরি হবে:

- **Variable:** `ENABLE_RELEASE_BUILD` = `true`
- **Secret:** `KEYSTORE_BASE64` (আপনার `.jks` কীস্টোরের Base64 টেক্সট)
- **Secret:** `STORE_PASSWORD`
- **Secret:** `KEY_PASSWORD`
