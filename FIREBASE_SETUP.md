# Firebase setup

1. **Project**: create one at console.firebase.google.com and add an Android app with package `com.example.khaata`.
   Download `google-services.json` into `app/`.
2. **Authentication** → Sign-in method → enable **Email/Password**.
3. **Firestore** → create a database (production mode), then deploy the rules in this folder:
   `npm i -g firebase-tools && firebase login && firebase use <project-id> && firebase deploy --only firestore`
   (or paste `firestore.rules` into the console's Rules tab).
4. **First admin**: sign up in the app, then in Firestore open `users/<your uid>` and set `role` to `ADMIN`.
   After that you can promote/deactivate others from Admin lab.
5. **Push server**: Project settings → Service accounts → Generate new private key → save as
   `server/serviceAccountKey.json` (git-ignored), then:
   ```
   cd server && npm install && node index.js
   ```
   Keep it running anywhere with internet (VPS, Pi, Render/Railway worker). It listens to `notifications/`
   in Firestore, sends the FCM push, and deletes the request.
6. Run the app on a real device or a Google Play emulator image.

## How it works
- **Offline**: Firestore's local cache serves reads; writes made offline are queued and uploaded automatically on reconnect.
  Log in / sign up / change password / delete account need a connection.
- **Shared bills**: `bills/{id}.participants` lists everyone on the bill; all of them can edit or delete it (last write wins).
- **Profile picture**: 256px JPEG, base64, in `users/{uid}.photoBase64`.
- **Push**: app writes `notifications/{id}` → server → FCM. Tokens live in `users/{uid}/devices/{token}`.
