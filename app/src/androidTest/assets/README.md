# Android transport fixtures

- `transport-tone.mp3` is a synthetic 440 Hz tone generated locally; no radio programme or third-party recording is embedded. Recreate with:
  `ffmpeg -f lavfi -i sine=frequency=440:sample_rate=44100 -t 12 -ac 2 -c:a libmp3lame -b:a 128k transport-tone.mp3`
- `transport-loopback.p12` contains a public TEST-ONLY loopback certificate/private key. Its password is fixture data, not a credential. It is not part of the production APK. `TransportLoopbackServer` temporarily trusts that certificate for the test process and restores the previous socket factory on close; it never disables hostname verification or changes production networking policy.

The full-player test checks Android MP3 extraction/decoding, separate ICY metadata and a progressing playback timeline to EOF. An emulator running without host audio does not prove audible continuity or physical-phone behavior.
