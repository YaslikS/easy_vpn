# EasyVpn

[![Android Min SDK](https://img.shields.io/badge/Min%20SDK-26%2B-brightgreen.svg)](https://developer.android.com)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-37-blue.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.x-purple.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-green.svg)](https://developer.android.com/jetpack/compose)
[![Hilt](https://img.shields.io/badge/DI-Hilt-orange.svg)](https://dagger.dev/hilt/)
[![License](https://img.shields.io/badge/License-GPLv3-red.svg)](https://www.gnu.org/licenses/gpl-3.0)

**EasyVpn** is an Android VPN client with selectable **Hiddify Core** and **sing-box** backends. It integrates them through the standalone [`easy_hiddify_lib`](https://github.com/YaslikS/easy_hiddify_lib) and [`easy_singbox_lib`](https://github.com/YaslikS/easy_singbox_lib) Android SDKs.

The app uses **Jetpack Compose**, **Hilt**, and **Room** and supports subscriptions, advanced routing, and per-app split tunneling.

## Production App Bundles

Use `:app:bundleProdRelease` or Android Studio's signed `prodRelease` bundle action.
The build reserves its `versionCode` on the shared release Git remote before signing.
It requires Git write access to `refs/tags/easy-vpn-version-code/*`. Reservation tags
contain no source history. If two builds pick the same code, one fails; rerun it to
pick the next code. A signing failure can leave a reserved code unused, which is
intentional. Do not delete reservation tags.

For the first build, pass `-PpublishedVersionCode=<code>` if Google Play already
has a version code higher than the value in `version.properties`.
Debug builds and APK versioning do not use the reservation remote.

---

## ✨ Application Features

- 🛡 **VPN Connection & Server Management:**
  - Starting and stopping connections via **VLESS** (REALITY, TLS, Flow), **Trojan**, **Shadowsocks**, and raw **JSON** configurations.
  - Adding, editing, deleting, and copying multiple server configurations saved locally.
- ⚙️ **Advanced Settings & Routing:**
  - **AdBlock (geosite):** Blocks ads and trackers at the DNS level.
  - **FakeIP:** Drastically accelerates DNS resolution for faster browsing.
  - **Multiplexing (Mux):** Combines multiple connections to reduce latency and save battery.
  - **LAN Proxy Share:** Opens a local HTTP/SOCKS5 proxy (port 10808) to share the VPN with other devices on your Wi-Fi.
  - **Network Tuning:** Custom DNS, MTU settings, IPv6 toggling, Strict Route, and LAN Bypass.
- 📱 **App Selection (Split Tunneling):**
  - Automatic scanning of all installed applications on the device.
  - Passing the list of selected `packageName`s to the VPN service for traffic splitting.
  - Custom direct domains bypassing the VPN (e.g., `*.ru`, `sberbank.com`).
- 📝 **Diagnostics & Monitoring:**
  - Real-time connection speed and total traffic usage display.
  - Dedicated **Log Screen** to view and share core diagnostic logs in real-time.
- 🎨 **Modern UI / UX:**
  - Entirely built with **Jetpack Compose** using Material Design 3 guidelines.
  - Edge-to-edge support with nested `Scaffold` architecture.
  - Toggling UI element states is locked during an active VPN connection for safety.

---

## 🏗 Project Architecture

The project is divided into standalone modules:

```text
easy_vpn/
├── app/                  # Compose UI, navigation, and Android entry points
├── business/             # Models, contracts, and connection workflows
├── data/                 # Android adapters for storage and VPN SDKs
├── database/             # Room database and persisted settings
├── uikit/                # Shared Compose components and theme
├── easy_hiddify_lib/     # Hiddify Core Android SDK (Git submodule)
└── easy_singbox_lib/     # sing-box Android SDK (Git submodule)
```

### Key Components:
- **`MainApplication`** — Android application entry point and SDK bootstrap.
- **`MainScreen` / `ServerViewModel`** — main VPN control screen: start/stop, traffic stats, and CRUD operations for your saved servers/configs.
- **`AppsScreen` / `AppsViewModel`** — split tunneling screen with a searchable list of installed applications and toggles.
- **`SettingsScreen`** — VPN configuration and core selection through the settings repository.
- **`LogScreen`** — real-time console log viewer to debug connections.
- **`AppsDao` / `ServerDao`** — data layer for working with the Room local database.

---

## 🛠 Cloning and Building the Project

### Importing servers and subscriptions

Choose **Add → Import servers** on the main screen to paste a server URI, a newline-separated
list (plain text or Base64), or an HTTPS subscription URL. Refresh a saved
subscription from the main screen or its settings. Saving a preview replaces
only that subscription's list; a failed or empty download leaves it intact.
Deleting a subscription also deletes its servers. Expiration is shown when the
subscription response provides `expire` in the `Subscription-Userinfo` header.
Supported links: `vless://`, `trojan://`, `ss://`, `hysteria2://`, `hy2://`.
Hysteria2 certificate pinning and port hopping are not supported.

The server test measures an HTTPS request through each proxy using the selected
VPN core. The test URL and timeout are configurable in **Settings → Ping**.

Android deep links can control the VPN or open the import preview:

| Type | Link format |
| --- | --- |
| Connect VPN | `easyvpn://connect` |
| Disconnect VPN | `easyvpn://disconnect` |
| Toggle VPN | `easyvpn://toggle` |
| Single server | `easyvpn://import/server?data=<percent-encoded URI>` |
| Server list | `easyvpn://import/servers?data=<percent-encoded text or Base64>` |
| Subscription | `easyvpn://import/subscription?url=<percent-encoded HTTPS URL>` |
| Subscription list | `easyvpn://import/subscriptions?data=<percent-encoded text>` |

Separate links in a list with newlines (`%0A`). Subscription lists support up to 20 HTTPS URLs and are reviewed and confirmed one at a time. Closing the import discards the remaining queue. VPN links use the regular VPN permission flow.

For example: `easyvpn://import/subscription?url=https%3A%2F%2Fexample.org%2Fservers.txt`.

Both VPN SDKs are Git submodules and use Git LFS for their native AARs. Install Git LFS, then clone recursively:

```bash
# Cloning the project along with all submodules
git clone --recursive https://github.com/YaslikS/easy_vpn.git
cd easy_vpn
git submodule foreach 'git lfs pull'
```

If you have already cloned the project using the standard command, fetch the submodules manually:

```bash
git submodule update --init --recursive
git submodule foreach 'git lfs pull'
```

Open the project in **Android Studio** and click **Sync Project with Gradle Files**.

---

## ⚖️ License and Disclaimer

This project is distributed under the **GNU General Public License v3.0 (GPLv3)**.

### Third Parties and Components:
- **[easy_hiddify_lib](https://github.com/YaslikS/easy_hiddify_lib)** — Android wrapper library over the VPN core.
- **[easy_singbox_lib](https://github.com/YaslikS/easy_singbox_lib)** — Android wrapper library over sing-box.
- **[hiddify-core](https://github.com/hiddify/hiddify-core)** — VPN core ([GPLv3 License](https://github.com/hiddify/hiddify-core/blob/main/LICENSE)).
- **[sing-box](https://github.com/SagerNet/sing-box)** — Universal network proxy platform ([GPLv3 License](https://github.com/SagerNet/sing-box/blob/main/LICENSE)).

### ⚠️ Disclaimer
The application and source code are provided on an **"AS IS"** basis solely for educational and research purposes. The author assumes no responsibility or liability for the use of this software, potential network blocks, or violations of local laws. Users are solely responsible for complying with the laws of their country when using VPN technologies.
