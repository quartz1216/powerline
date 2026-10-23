# Powerline Privacy Policy

Powerline is a keyboard launcher for Android. Press Alt+Space on a physical keyboard and a search panel opens over whatever you are doing.

## Summary

- Powerline does not have the `INTERNET` permission. It cannot send anything anywhere.
- It does not read screen content and does not record keystrokes.
- The only data it keeps is your Powerline launch history and search settings, stored on the device.
- It shows no ads and contains no analytics or tracking SDKs.

## Accessibility service

Android only lets an app catch a key combination like Alt+Space from anywhere through an accessibility service. Powerline uses one for exactly two things:

1. **Detecting Alt+Space.** The service receives hardware key events so it can recognise Alt+Space. Every other key is passed straight through. Keys are not logged, stored or sent anywhere.
2. **Closing the panel when you switch apps.** The service receives window-change events and looks only at the package name of the app that came to the front. If it is not Powerline, the system UI or your keyboard, the panel closes.

The service is configured with `canRetrieveWindowContent="false"`, so Android does not let it read text or other content on screen.

The search panel is drawn by this service as an accessibility overlay window.

## Data stored on the device

Powerline keeps these in its private app storage:

| Data | Contents | Why |
|---|---|---|
| Launch history | Package name, launcher activity and time of the last 100 apps you opened from Powerline | "Recent apps" row and ranking of frequently used apps |
| Search settings | Function switches, your search engines, share aliases and bookmarks (an alias with an app, a link or an intent you entered), whether app results show package names, and whether the keyboard opens in ASCII input | Your choices on the status screen |

Searches, calculator input, web queries and shared text are not saved.

Only the search settings are included in Android Auto Backup (your Google account backup or a device-to-device transfer), so they come back when you restore a device. Launch history is never backed up; it stays on this device. Uninstalling Powerline deletes all of it.

## Installed apps

Powerline does not ask for the permission to see every installed app (`QUERY_ALL_PACKAGES`). It sees only the apps it needs: apps you can launch from your launcher (so they can be searched and launched), apps that open web links (for the icon of the app that opens each search engine), apps that accept shared text (for your share aliases), and the system settings pages and panels (so the System function lists only those your device has). The list stays on the device.

## Web search, sharing and copying

- **Web search and URLs**: nothing is sent while you type. Only when you choose a web result does Powerline ask Android to open the URL. That app (your browser, YouTube and so on) then handles it under its own privacy policy.
- **Share**: choosing "Share text" opens the Android share sheet with your text. The app you pick receives it.
- **Calculator**: choosing a result copies it to the clipboard.
- **System**: choosing a result opens that settings page or panel, turns the flashlight on or off, or sends a media key (play/pause, next, previous) to the app playing media. Nothing is stored and no permission is needed.

## Contact

Questions or problems: open an issue at https://github.com/quartz1216/powerline/issues
