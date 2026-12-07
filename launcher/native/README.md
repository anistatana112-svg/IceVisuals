# IceVisuals Launcher 2.0.4 — Glacier Dashboard
Native Windows WPF, .NET 8 self-contained x64 executable. No PowerShell process at runtime.
The application icon and UI use the supplied IceVisuals logo. The winter landscape is original voxel-style illustration generated specifically for this launcher.

## Install
1. Download and run IceVisuals-Launcher.exe. No separate .NET installation is needed.
2. Choose memory in Settings. IceVisuals supports Minecraft 1.21.11, Fabric; the mod is always checked against stable releases from the official IceVisuals repository.
3. For direct Microsoft sign-in, enter the project's approved and allowlisted Microsoft Application Client ID (public client/device flow) and click Sign in. Only licensed Minecraft Java profiles are accepted. Passwords are only entered in Microsoft's browser. Tokens are kept in memory and not stored on disk.
4. Without an approved ID, use the official-launcher mode. Start the official Minecraft Launcher once, sign in, close it; then choose Installations → Official launcher. Select the IceVisuals profile there.
5. For direct launch, the launcher downloads game assets and Java using CmlLib.Core from official distribution, then starts Minecraft.

Game files: %APPDATA%\IceVisualsLauncher\game. Existing worlds and other profiles are not deleted. The launcher writes only its own mod files and installation data. In official mode it backs up profile JSON before registering IceVisuals.
Language: RU / EN interface. Skin page uses signed-in Minecraft profile and links to official skin management.

Build: dotnet publish -c Release -r win-x64 --self-contained true. CmlLib.Core 4.1.0 (MIT) is used for Minecraft installation and process construction. See https://github.com/CmlLib/CmlLib.Core. Unsigned portable binary.

IceVisuals website account: use the sidebar profile. The launcher shares the device-bound account.session with the mod in the isolated game directory. Microsoft authentication remains separate for licensed Minecraft launch. Local PNG skin: 64×64, classic model; remote synchronization requires updated Community client and verified Minecraft profile.

HTTPS troubleshooting: the launcher retries a TLS handshake with TLS 1.2 (standard certificate validation remains enabled). If native HTTPS is unavailable, use the website sign-in option, verify the request fingerprint, and paste the signed code into the launcher. The mod reuses that session.
