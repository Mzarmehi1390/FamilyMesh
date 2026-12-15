# FamilyMesh Work Log

## 2026-02-25 — The third review round: healing old installs, softer light

- **"Not allowed to invite" on an owner's phone, for good:** the guided
  onboarding gained the pin in the previous round, but installs that had
  already created a family kept the established-but-unpinned owner. The
  invite flow now heals itself — an established owner without a pin is
  pinned on the spot, idempotently, before the invitation is built.
- **"It didn't work, try again" on the guest:** re-scanning the same code
  after a failed send refused the ceremony (the invitation row already
  existed); a retry now continues it, and the request/decision/acceptance
  send windows widened from 20 to 60 seconds for slow Bluetooth discovery.
- **Settings' top rows are gone:** the pairing row left settings (the + is
  the entry) and the guide moved to a quiet row at the bottom. The list now
  reads: This device, Lock, Privacy, Language, Theme, Guide.
- **Light-mode shadows cooled** from 0xFFBCC5D1 to 0xFFD5DBE2, close to the
  page colour, so the dark edge reads as depth rather than a hard outline.

## 2026-02-25 — The polish pass from the second review

- **The lock no longer lags:** `verifyPin`/`setPin` ran their six hundred
  thousand PBKDF2 rounds on the caller's thread — the main thread — and froze
  the gate; both moved to `Dispatchers.IO` in the repository. The PIN field
  now opens the numeric pad, not the full text keyboard.
- **The first run no longer asks for a display name.** The name lives in
  settings → This device, and the onboarding reads the profile it already
  holds for the owner record and the join code.
- **Overlays own the tab bar:** the help and pairing screens are full-screen
  overlays, so the bottom bar now hides while they are open — and any tab tap
  closes an overlay first, so a tap never lands behind it.
- **The guide matches the app:** the connect steps shrank to the one-scan
  ceremony, the "what this app is" text names the three radios (Bluetooth,
  the LAN tunnel, serverless P2P), and the security paragraph describes the
  signed-invitation chain instead of a manual fingerprint comparison.
- The top bar gained breathing room (12/10 dp).

## 2026-02-25 — One QR, zero extra steps (ADR 0042 amendment)

- **The invitation itself is the approval.** The owner no longer taps
  anything: a guest's verified join code is answered automatically, because
  the invitation the device created and is showing is already the signed
  consent. Every signature, window, ledger, and finalization check still
  runs; only the redundant tap left.
- **The screen is the role.** No chooser: a pinned owner opens the invite
  flow, everyone else the scan flow, from every entry point (the + button,
  the onboarding's join path, and settings).
- **The QR shows itself** the moment the invite is created, and the manual
  invitations screen left the navigation — one path into the app, one way to
  connect.

## 2026-02-25 — One scan, one tap: the ceremony rides the mesh (ADR 0042)

- **The pairing ceremony is now one scan per side plus one tap.** After the
  guest scans the invitation once, the guest's signed join code, the owner's
  one-tap decision, and the guest's signed acceptance all travel over the
  running radio (`MeshRuntime.pairingMessages` / `sendPairingArtifact`, with
  retries until the link is up) instead of four QRs. Every artifact stays the
  same signed text the same services verify.
- **The "not allowed to invite" bug is fixed:** the guided onboarding now
  pins the owner it establishes — the pin is the only thing the membership
  resolver reads, and its absence refused the owner's own invitations.
- **Android's back button follows the screen stack now**: setup sub-screens
  close to the settings list, the chat closes to the chat list, and the
  verification sheet and settings close before the chat does.

## 2026-02-25 — The review round: shadows, one settings entry, one guide

- **The white shadows in dark mode are gone, and they were a real bug:**
  `neuRaised` read the system's dark flag instead of the app's, so the
  in-app dark theme on a light system drew light-mode shadows on the dark
  palette. `FamilyMeshTheme` now publishes `LocalDarkTheme` and the
  neumorphic shadows follow the app's choice; the dark lit edge also cooled
  from 0xFF3B5065 to 0xFF2E4156, closer to the surface it rises from.
- **One settings entry:** the gear left the chat list's top bar — settings
  lives in the bottom tab alone.
- **The guide no longer reopens on every launch:** the onboarding gate used
  to fire on the settings store's first (still-empty) read and pin the guide
  open; it now waits for the persisted flag to load before it decides.
- CI is green on the relay, LAN tunnel, libp2p transport, and multi-hop
  relaying commits.

## 2026-02-25 — Multi-hop relaying, battery, and automatic radio choice

- **Store-and-forward relaying (ADR 0041).** A device whose links do not
  include the recipient now carries the envelope onward: `MeshRuntime` routes
  every inbound payload first, wraps relayed copies in `MeshRelayFrame`
  (`FMF1` magic, TTL, sealed envelope untouched), re-broadcasts to every
  other link, and drops repeats and expired hops. The sealed envelope's own
  header names the recipient, so no wire change for direct sends and no
  decryption anywhere on the path. The `tryEmit`-on-a-Channel compile error
  from the libp2p commit became `trySend`.
- **The radio chooses itself.** The foreground service starts Bluetooth when
  the adapter is on and the local-network tunnel when it is not — the app
  still connects over the shared Wi-Fi on its own, with no button.
- **Battery:** the LAN tunnel announces every 4 s until the first link
  exists, then every 15 s until the mesh empties again — the listener is
  passive, discovery is what costs.

## 2026-02-25 — The internet path, the Zemzeme way

- **Libp2p joined as the serverless internet transport (ADR 0040).** The same
  `golib.aar` the open-source Zemzeme app ships wraps go-libp2p: peers find
  each other on the public DHT bootstrap network and deliver sealed envelopes
  on one GossipSub topic per family. No relay server of our own, nothing to
  configure. Wire line `FMW1|<device key ID>|<base64 envelope>`, refused when
  any part deviates; a recent-hash cache suppresses gossip duplicates.
  `MeshRadio.P2P` joined the runtime and the radio cards; the relay stays as
  the blocked-network fallback.
- The owner decision's merged branch (Kotlin does not smart-cast an `is A,
  is B` branch) became a local shared function, the last compile error from
  the LAN commit.

## 2026-02-25 — The serverless local-network tunnel

- **New `LanTcpMeshTransport` (ADR 0039)**: phones on one Wi-Fi find each
  other with a UDP broadcast announce (key ID + TCP port, magic `FMLN`) and
  open a direct TCP tunnel per found device — no server, no endpoint, no
  configuration. The tunnel carries the same bounded link frames as BLE and
  Wi-Fi Direct, bound to a device key ID by a hello; a deterministic rule
  (greater key ID keeps its dial) collapses the double-dial case to one
  tunnel. `MeshRadio.LAN_TCP` joined the runtime and the radio cards.
- Honest boundary, recorded in the ADR: two phones on *different* networks
  cannot find each other with zero infrastructure (NAT needs a rendezvous),
  so the relay stays the cross-network path; the LAN tunnel covers the
  same-network case completely serverless.
- `FamilyLeaveServiceTest`'s fake family repository learned
  `renameFamilySpace`, the interface member the previous commit added.

## 2026-02-25 — The first run runs once, and Bluetooth asks for itself

- **Onboarding became a one-time path.** A persisted `onboardingDone` flag
  (`AppearanceSettings`, DataStore key `appearance_onboarding_done`) closes the
  guide for good: once it finished — or the user left it to join a family by
  invitation — the app opens on the chat list even before a family exists, and
  the + button reopens the ceremony. The guide itself no longer re-asks for a
  name the device already holds; it resumes at the family step.
- **Bluetooth stopped depending on luck.** The app asks for the three
  Bluetooth permissions on the first launch (the foreground service starts the
  moment any of them is granted), and the radio button checks the adapter
  first: Bluetooth off says so plainly and raises the system's enable prompt,
  then requests the permissions and starts.
- **One invitation entry, one way to make it.** The bottom bar carries Chats
  and Settings; the + button opens the guided pairing directly, and the manual
  invitations screen moved under Settings → Advanced. `createSignedInvitationText`
  (new `InvitationFactory`) replaces the three copies of create-sign-encode in
  onboarding, pairing, and the manual list, and the owner's decision branches
  for issued and already-issued artifacts merged into one.
- **Families are editable.** `FamilySpaceRepository.renameFamilySpace` (a
  plain UPDATE, no migration) and a rename dialog on each family row.

## 2026-02-25 — Crypto hardening and the internet relay client

- **PBKDF2 raised to 600,000 iterations** (OWASP's 2023 floor for
  PBKDF2-HMAC-SHA256). Existing PINs keep their stored count and verify
  unchanged; only newly set PINs pay the higher cost.
- **Fingerprint comparisons became constant-time** where the user's typed or
  confirmed fingerprint is checked: the onboarding service and the claim
  issuance service now compare through `MessageDigest.isEqual`.
- **The internet relay client is implemented** (ADR 0038):
  `InternetRelayTransport` in `:core:transport` carries the same opaque
  payloads as BLE and Wi-Fi Direct over an OkHttp WebSocket — binary frames
  `[version][sender-ID length][sender ID][payload]`, a hello that registers
  the device's key ID, peers learned from inbound frames, ping keepalives,
  and a failed-closed start when no endpoint is configured. No
  relay-specific crypto; the sealed envelope and signatures remain the only
  trust.
- `MeshRadio.INTERNET_RELAY` joined the runtime: the endpoint comes from a
  new persisted `RelaySettings` (`DataStoreRelaySettings`), asked in a dialog
  on first use and stored under Advanced's radio card, and the manifest
  carries `INTERNET`. The radio card in the chat explains what the relay is
  and is not.
- Route test: `InternetRelayTransportTest` proves two transports exchange
  exact bytes through a fake relay (MockWebServer). The relay server itself
  still needs to be deployed; until then, choosing the internet radio fails
  closed with the other radios untouched.

# FamilyMesh Work Log

## 2026-02-25 — The pairing ceremony becomes one guided screen

- The user's verdict: making a family and joining one was the hardest thing in
  the app — five artifacts, four screens, copy-paste between phones. The
  whole ceremony now lives in **PairingScreen**: pick a role once (*I made
  this family* / *I have an invitation*), then every step is one scan or one
  button — invite → scan the guest's code → accept → scan the acceptance for
  the owner; scan the invitation → compare fingerprints → show the join code →
  scan the approval → show the acceptance for the guest.
- The applicant's request and its invitation claim now travel inside a single
  `FMJOIN1.` join code (`PairingBundleCodec`): the owner device scans once and
  reads "who wants in, and who invited them". Both halves are the exact signed
  texts the existing services verify — `FamilyPairingService.receiveJoinCode`
  stores the request through the same proof-acceptance path and checks the
  claim against the inviter's authority, and nothing is approved without the
  owner's tap and a signed decision (ADRs 0029/0037 untouched).
- `FamilyPairingService.buildJoinCode` builds the guest's single code from a
  confirmed invitation; typed results for every refusal.
- The pairing screen opens as an overlay from onboarding ("I have an
  invitation"), from the setup list's first row, and stays out of the screen
  stack, so the screen underneath is never discarded.
- ADR 0038 records the secure internet relay design: one more untrusted
  `MeshTransport` over WebSocket, opaque channel IDs, no server trust, pairing
  and messages riding the same signed envelopes. Implementation waits on a
  hosted relay endpoint; the app stays offline-first either way.
- Tests: `PairingBundleCodecTest` (round-trip of both halves, refusal of wrong
  prefix, missing half, swapped order, corrupted half).

# FamilyMesh Work Log
# FamilyMesh Work Log

## 2026-02-24 — The ease pass, step 5: the guided first run

- A fresh install with no family anywhere now opens a guided flow instead of
  the help screen: **your name** (saved to the device-local profile), **create
  a family or join with an invitation** (the join path hands over to the
  invitations tab, the create path continues), **the owner decision** in plain
  words with the same warning the setup screen carries, and **the first
  invitation** created inline and shown as text and QR. The help screen stays
  one tap away from the footer for the first two steps, and "Done" lands on
  the chat list. The technical screens still exist; this is only the path
  through them, and the join path never invents a family.
- This closes the ease pass recorded in `docs/ux.md`; the remaining checks are
  the two-device checklist in `docs/verification.md`.

# FamilyMesh Work Log

## 2026-02-24 — The ease pass, step 4: the everyday actions on the header sheet

- The peer sheet the header opens now carries the radio on its surface — its
  current status line and the enable-Bluetooth button — so starting the radio
  no longer requires the technical settings screen. Verify the peer is already
  the sheet (tap the header) and search is already the header's magnifier, so
  all three everyday actions sit one tap from the conversation, and the
  technical work stays behind the gear.
- `docs/ux.md` ticks the ease pass down to the guided first run.

# FamilyMesh Work Log

## 2026-02-24 — The ease pass, step 3c: reply on a long-press

- New `ReplyQuoteCodec` (`FMR1.`): a reply is the quote record — the quoted
  sender's display name (unverified text, ADR 0032) and a one-line excerpt —
  followed by the reply text, all inside the message body. The sealed
  envelope, the message row, and search change not at all; a malformed record
  is not an error, it simply renders as the plain text it is. One-line fields
  collapse newlines, so an excerpt can never smuggle a second record line.
- The chat screen: long-pressing a bubble opens an actions dialog — reply,
  copy, delete — where the delete dialog used to be; the reply puts a preview
  bar above the composer, and sending composes the body with the record on
  top. Bubbles render the quote as a card with a leading accent bar; the
  composed body stays inside the send service's plain-text bound, and a too
  long reply is refused with a sentence, not truncated silently.
- Tests: `ReplyQuoteCodecTest` (round trip with Persian, newline collapse,
  plain text is not a reply, malformed records stay plain, oversized fields
  refused).

# FamilyMesh Work Log

## 2026-02-24 — The ease pass, step 3b: the peer's read state on outgoing bubbles

- Sealed read receipts (ADR 0024 extension): a new `READ` content type whose
  plaintext is a bounded `ReadReceipt` — the family and a watermark time; a
  new `MessageDeliveryState.READ`, appended last so stored strings keep their
  meaning. The receive service applies it: outgoing messages of that
  conversation sent at or before the watermark and currently SENT or DELIVERED
  become READ; queued stay queued (they never left), failed stay failed, and a
  late delivery receipt never demotes a READ message. No schema migration —
  the delivery column already holds a string.
- Opening a chat with unread messages now also sends the receipt to the peer
  through `MeshRuntime.sendReadReceipt`, best effort; the next open catches a
  peer up. The bubble and the chat-list row render READ as the double check in
  the delivered colour, announced as "خوانده شد" / "Read".
- Tests: `ReadReceiptTest` (round trip, trailing data, oversized),
  `MessagingDaoTest.markingOutgoingRead_upgradesSentAndDeliveredOnly` (only
  SENT/DELIVERED, only the named conversation, only at or before the
  watermark).

# FamilyMesh Work Log

## 2026-02-24 — The ease pass, step 3a: an unread count on the chat list

- Room v17: `chat_messages.readLocallyAtEpochMillis` (`NOT NULL DEFAULT 0`,
  `MIGRATION_16_17`), so a row written before v17 — never opened on this
  device — stays unread. The chat-list query counts a conversation's incoming
  messages with a zero mark as `unreadCount`.
- Opening a conversation marks all of its incoming messages read
  (`MessagingRepository.markIncomingRead`), so a row counts only what was seen
  elsewhere. This is a local view change: the peer is told nothing, which the
  code states in place. The unread badge joins the delivery mark and the
  queued badge on a row.
- The migration test now builds the v16 shape (the invitation-bound columns)
  and a v16 row keeps the invitation it was bound to; `MessagingDaoTest` proves
  the mark clears only the open conversation's incoming rows.
- Next in the ease pass: the peer's read state on outgoing bubbles (a sealed
  `READ` receipt, ADR 0024 extension) and reply on a long-press.

# FamilyMesh Work Log

## 2026-02-24 — The ease pass, step 2 completed: the decision and acceptance ride QR too

- The owner screen shows the generated decision (`FMOD1.`) as a QR next to its
  copy action, and its decision-paste field gains *Scan with camera*.
- The finalization screen: the owner's decision paste field and the
  acceptance-paste field each gain *Scan with camera*, and the applicant's
  signed acceptance (`FMJA1.`) shows its QR next to copy.
- Every scan only fills its field: the acceptance, acceptance-record, and
  finalize buttons still run the signature and trust checks, so a scan alone
  records nothing. This completes the three QR exchanges of the ease pass; the
  text path remains the fallback everywhere.

# FamilyMesh Work Log

## 2026-02-24 — The ease pass, step 2: pairing by QR instead of copied text

- New QR bridge (`app/ui/qr/`): `QrCodec` draws a signed payload as a QR
  bitmap and `QrFrameReader` reads one camera frame back; the payload itself
  never changes, so signatures verify exactly as they do on the text path.
  CameraX feeds the frames (`STRATEGY_KEEP_ONLY_LATEST`, rotated per
  `imageInfo.rotationDegrees`, unbound when the screen leaves), ZXing reads
  them, and the round trip — encode, draw, re-read — is proven with Persian
  text in `QrCodecTest` under Robolectric.
- `QrScannerScreen` is a full-screen lens: the back camera in a rounded view,
  the hint below, and the camera permission asked on the spot with the text
  path still available. `QrCodeDialog` shows a payload as a picture next to
  its copy action.
- The invitations screen wires four points: a created invitation shows its QR
  next to copy, a stored claim shows its QR, and the invitation field and the
  request-code field each gain *Scan with camera* — the scan fills only the
  field; the inspect and fingerprint-confirm buttons still gate the store, so
  trust is compared before it is pinned.
- Dependencies added with the user's approval: ZXing core 3.5.3 (no
  transitive dependencies) and CameraX 1.4.2; the manifest carries the camera
  permission with `uses-feature ... required="false"`.
- Next in the ease pass: the owner's decision QR on the owner and finalize
  screens, then the read state, reply, and a shorter chat header menu.

# FamilyMesh Work Log

## 2026-02-24 — The ease pass, step 1: the setup list folds its ceremony away

- The setup root keeps the everyday surface up front: help, this device's
  profile, the lock, then language and theme. The manual ceremony — families,
  enrollment, owner decisions, finalization, privacy — moves into a new
  collapsible `SetupAdvancedSection`: one header row that opens with an
  animated turn (bouncy spring, RTL-aware chevron, 48 dp target with a
  TalkBack label), expanding vertically with a fade.
- This is step 1 of the ease pass recorded in `docs/ux.md`: the daily surface
  shrinks to the chat list, one chat, and the + button. Next: pairing by QR
  scan instead of copied text blocks (needs the camera permission and a small
  QR library — flagged to the user before adding a dependency), then the read
  state, reply, and a shorter chat header menu.

# FamilyMesh Work Log

## 2026-02-24 — Launch-crash hunt, lock-first gate, and the soft spring pass

- The user reported the app failing to open after the welcome commit. CI
  compiled and passed, so a new launch smoke test
  (`app/src/test/.../FamilyMeshAppSmokeTest.kt`) now runs the real graph —
  Koin, Room, DataStore, and the first frame of the whole app under Robolectric
  — so a device-only launch crash reproduces in CI with its stack trace.
  Two defects found and fixed by review while hunting:
  1. the lock gate sat behind the welcome gate, so an installation with a PIN
     opened the welcome screen without asking; the lock now gates everything,
     including the welcome screen (ADR 0033);
  2. the locale wrapper replaced `LocalContext`, so `context as? FragmentActivity`
     failed and the biometric prompt could never host; the lock now takes the
     activity from `LocalActivity`.
- The dynamic pass the user asked for: every press and selection now moves on a
  slightly bouncy spring (`DampingRatioMediumBouncy`) — the
  loose-but-solid feel of iOS animations: `NeuButton`, the tab chips, the chat
  FAB, the welcome cards and theme chips, and the screen transition, which now
  slides in with a low-bounce spring. The corners went softer everywhere
  (shapes grew from 8/12/16/20/28 to 12/16/20/26/32, bubbles 18→20 with a 6 dp
  inner corner, composer 24→28), so icons, surfaces, and edges read round and
  gentle while the raised/inset neomorphic depth keeps them solid.

# FamilyMesh Work Log

## 2026-02-24 — Welcome screen, in-app language and theme, and a livelier UI

- New `AppearanceSettings` (interface in `core/common`, DataStore
  implementation in `core/storage`): language `fa`/`en`, theme mode
  `system`/`light`/`dark`, and the welcome-done flag. Wired in `AppModule`.
- **Welcome screen** (`app/ui/welcome/WelcomeScreen.kt`): a fresh install opens
  it first — the app's tagline, the language as two raised cards
  (فارسی / English, each written in its own language on purpose), the theme as
  three chips, and a Start button that records the choice and never returns.
  The screen enters with a fade and slide.
- **In-app language**: `FamilyMeshApp` wraps the tree in a locale-wrapped
  context, configuration, and layout direction, so switching to English
  re-reads every resource and mirrors the layout with no restart. The same two
  choices sit in the setup list's new *Appearance and language* section as
  radio dialogs that save on pick.
- **In-app theme**: `MainActivity` reads the theme mode and passes it to
  `FamilyMeshTheme`; system, light, and dark apply at once.
- **The + button sits low again**: it left the Scaffold's floating slot and is
  placed 4 dp above the tab bar's panel, the list keeps 88 dp of bottom room,
  and its background gutter reaches the screen edge so the bar reads as part
  of the bottom, not as a panel floating high.
- **Livelier UI**: screen changes cross-fade with a slide (`AnimatedContent`),
  `NeuButton` sinks and shrinks under the finger instead of a ripple, tab chips
  scale and tint on selection and press, and the FAB scales on press.
- Strings: welcome and appearance rows in both `values/` and `values-en/`.

# FamilyMesh Work Log

## 2026-02-24 — Real neomorphism, Android 15 nav-bar insets, and one fewer tab

- `neuRaised` rewritten to draw true neomorphic depth: the shape is drawn twice
  on the native canvas with a `BlurMaskFilter` — a light shadow offset toward
  the top-start edge and a dark one toward the bottom-end edge — then filled
  with the surface colour, so a control reads as pressed out of the page
  instead of carrying a Material elevation shadow. A pressed surface now takes
  the inset look: the same shadows are drawn clipped inside the shape, so the
  edges sink, and `NeuButton` answers a press by sinking inward instead of a
  Material ripple. Shadow colours stay in the palette (light and dark schemes).
- The bottom tab bar takes `navigationBarsPadding()`, so on Android 15, where
  edge-to-edge is enforced, the gesture navigation bar no longer sits on top of
  the tabs; on older versions the inset is zero. The lock gate, drawn outside
  the Scaffold, clears the system bars itself.
- The setup tab is gone from the tab bar: setup stays reachable from the gear
  on the chat list header, and the two everyday destinations (chats,
  invitations) are what remain.
- README's neomorphism section describes the new drawing and the insets.

# FamilyMesh Work Log

## 2026-02-24 — Family group, onboarding, biometric lock, and its proof

- The family group conversation: a group row at the top of the chat list
  opens a view with an empty peer slot; the header states one message goes
  to every member; the view merges every pairwise conversation of the
  family; sending a text, photo, file, or voice note seals one envelope per
  enrolled member and reports reached/queued/failed; the queued retry
  flushes the whole family; incoming group bubbles carry the sender's
  display name. The cryptography stays the pairwise scheme — no new key
  material, no schema change.
- The fan-out is proven by `GroupFanoutTest`: three linked identities, one
  sender and two members, one envelope per member over its own link, each
  member storing its own copy with its own message ID.
- Onboarding: a fresh install with no family opens Help and about first;
  the empty chat list offers the invite action and the help link directly.
- Biometric unlock (`androidx.biometric`, activity hosts the prompt) with
  the PIN as fallback, cleared with the PIN, and the lock re-arms on
  leaving the foreground.
- Label sweep finished: no raw enum labels or raw glyph checks remain in
  any screen; roles, states, and radios use shared Persian/English strings
  and Font Awesome icons.

## 2026-02-24 — Setup screens review: raw labels and glyphs
# FamilyMesh Work Log

## 2026-02-24 — Setup screens review: raw labels and glyphs

- Swept the remaining screens for the raw-label defect class: the
  enrollment screen printed the requested role as its enum value and the
  families screen printed member roles with underscore replacement; both
  use the shared role strings now. Every selected choice drew a raw
  checkmark character; `SelectedText` draws the Font Awesome check instead,
  the chat's empty state draws the chats glyph, the inspected invitation's
  role is labelled, and the already-active-radio message names the radio in
  Persian or English rather than `BLUETOOTH_LE`.

## 2026-02-24 — App lock re-arms on leaving the app
# FamilyMesh Work Log

## 2026-02-24 — App lock re-arms on leaving the app

- The lock gate had asked for the PIN only on the first composition; a
  lifecycle observer now clears the unlocked flag on `ON_STOP`, so every
  return to the app asks again while the process stays alive.

## 2026-02-24 — Two-device verification checklist

- Added `docs/verification.md`: the phase-by-phase checklist for the first
  real radio verification with two phones — identity and lock, owner
  bootstrap, the enrollment ceremony, the invitation path, the BLE (and
  optional Wi-Fi Direct) link, attachments and voice notes, removal with
  the ADR 0035 rotation and the out-of-sync rejoin check, and self-leave —
  with the expected outcome of every step and what the guide does not
  cover.

## 2026-02-24 — Voice notes as attachments

- Added the `VOICE` attachment kind (appended to the enum, so existing
  records keep their ordinal): MediaRecorder captures AMR-NB into the cache,
  the note is capped at 30 seconds so its bytes stay under the 48 KiB
  attachment cap, and stopping sends it through the same sealed path as
  photos and files.
- The composer's attach dialog gains a voice option behind the
  `RECORD_AUDIO` permission (added to the manifest), a red recording bar
  with elapsed time, discard, and send, and the bubble renders a
  play/pause row that plays the note from a temp file.

## 2026-02-24 — Two-phase pairwise key rotation (ADR 0035)

- Recorded why a naive rotation is impossible (the announcement would be
  sealed with the key it replaces) and the two-phase design in ADR 0035.
- `DeviceAgreementKeyManager` gains `prepareAgreementKey`,
  `commitAgreementKey`, and `discardPreparedAgreementKey`; the Keystore
  implementation keeps a prepared key under its own alias and switches the
  active alias on commit.
- New `REKEY` content type whose plaintext is a `FMAB1.` binding;
  `MessageSendService.sendRekey` seals it with the current pair (static
  derivation, no ratchet, not stored as a chat message) and
  `MessageReceiveService` opens it statically and reports
  `RekeyReceived`.
- `AgreementKeyRotationService` prepares, commits (clearing the family's
  chains), and discards; `AgreementKeyAcceptanceService.acceptRekey`
  verifies the binding, refuses a downgrade by the stored verified time,
  replaces the key, and drops the pair's chains. The peer-key repository
  gains `verifiedAtEpochMillis` and `replaceVerifiedAgreementKey`; the chain
  repository gains `deleteChainsForFamily`.
- `MeshRuntime` wires `applyRekey` and `rotateAndBroadcast` (commit only
  when at least one peer acknowledged); the service and the chat loop apply
  a received `REKEY` and rotate after a removal, and the chat screen shows
  the outcome.
- Tests: prepare/commit/discard with real ECDSA bindings, a rekey
  round-trip between two devices, and downgrade/already-current refusals.

## 2026-02-24 — Attachments over the sealed text envelope (ADR 0034)

- Added `FMAK1.` attachment records: an attachment rides the message body as
  Base64URL over a (kind, name-length, name, bytes) record
  (`core/common/domain/messaging/AttachmentModels.kt`, with codec tests).
- Raised the bounds to fit one attachment per envelope: AEAD plaintext
  4096 → 65536 bytes, `FMM1.` payload 8192 → 98304 bytes and text
  12000 → 120000 chars, stored body 2000 → 120000 chars; a plain text send
  keeps its own 2000-character bound in `MessageSendService`.
- `MessageSendService.send` takes an `OutgoingAttachment`, encodes the body,
  and stores the metadata; `MessageReceiveService` decodes the metadata and
  refuses a body that claims to be an attachment but does not decode.
- Room v14 → v15: `chat_messages` gains nullable `attachmentKind`,
  `fileName`, and `attachmentByteCount` columns; the repository maps them.
- Chat screen: a paperclip in the composer opens photo/file pickers, images
  are downscaled (≤ 1024 px long edge, JPEG quality steps down to fit), and
  bubbles render an image or a named file row. The chat list shows «عکس» or
  «فایل» instead of the encoded body.
- Pipeline test added: an image attachment round-trips between two devices
  with its content intact.

## 2026-11-03 — Repository synchronization and documentation correction

### Baseline

- Repository: `Mzarmehi1390/FamilyMesh`
- Branch: `main`
- Baseline commit: `5d1afe394178ead84d8f54219e28ee3ccf7c1675`
- Latest CI run at baseline: #41667652277 — success.

### Verified

- Enumerated the complete repository tree (146 entries).
- Inspected module structure, Gradle configuration, Android manifest,
  workflow, roadmap, architecture docs, identity/enrollment services,
  Room persistence and migrations, and home-screen enrollment flow.
- Confirmed no open issues or pull requests at synchronization.
- Confirmed the latest CI run passed unit tests, debug APK assembly, and
  artifact upload.

### Findings

- The code had advanced beyond README, roadmap, architecture, and membership
  documentation.
- The current signed enrollment payloads are custom fixed-order,
  length-prefixed v1 encodings; ADR 0001's COSE ESP256 profile remains
  proposed, not implemented.
- Owner-side authenticated-device records are local only and are not yet
  consumed by a production authorization resolver.
- No E2EE messaging, P2P transport, relay, revocation, or recovery exists.
- Gradle Wrapper and Android instrumentation validation remain outstanding.

### Documentation changes

- Corrected README and architecture/roadmap status to match implementation.
- Documented applicant acceptance and owner-side finalization.
- Added project status and handover records.
- Recorded protocol review as the next work package.

### Tests

No tests were executed by this documentation-only synchronization. The
reported passing tests are from the already completed GitHub Actions run
#41667652277 for the baseline commit.

### Next action

Audit the signed enrollment chain and document a reviewed protocol decision
before implementing authorization integration or network transport.

## 2026-11-03 — Close owner-pin trust-boundary gap

### Finding

`EnrollmentDecisionAcceptanceService` previously accepted a
`TrustedInitialOwner` supplied by its caller. The current UI checked
the pin before calling the service, but the service boundary itself did not
guarantee that the supplied owner key came from the local pin repository.

### Change

- Injected `InitialOwnerPinRepository` into the acceptance service.
- The service now resolves exactly one pin for the decision's family before
  checking or persisting the decision.
- Removed the caller-supplied trust parameter from the service API and UI.
- Updated Koin wiring.
- Added three tests: missing pin, different pinned key, and ambiguous pins.

### Verification

- Commit: `60f02eea4abe2d6ff8d9fe1d4c404724f049c1a8`
- CI run: [#41670679347](https://github.com/Mzarmehi1390/FamilyMesh/actions/runs/41670679347)
- Unit tests: passed.
- Debug APK assembly: passed.
- Artifact upload: passed.

### Remaining limitation

This closes the caller-injected trust-record gap. It does not protect against
compromise or arbitrary modification of the local application database and
does not replace an independently reviewed trust protocol.

## 2026-11-03 — Enrollment protocol boundary hardening

### Canonical transfer encoding

Audit confirmed that all four text envelope decoders used Java's URL-safe
Base64 decoder directly. The encoders emitted unpadded Base64URL, but the
decoders did not enforce that single representation. Added
`CanonicalBase64Url`, which checks the URL-safe alphabet, rejects padding,
decodes, and round-trips to require exact canonical representation. Applied
it to FMER1, FMOT1, FMOD1, and FMJA1. Added tests for canonical input,
padded aliases, and non-URL-safe alphabet input.

### Public-key algorithm constraints

The Android Keystore generator creates P-256 keys, and ADR 0001 proposes
P-256/SHA-256, but the verification paths previously accepted any EC curve
supported by the JCA provider. Added `P256PublicKeyParser` and applied it to
proof, owner trust bundle, owner decision, and applicant acceptance
verification. Added P-384 rejection and P-256 acceptance tests.

### Verification

- Canonical Base64URL commit: `918b03b75181f6aa541e5df296cc6ad8164c84e6`
  — CI #41671671596 passed.
- P-256 verification commit: `36e2d27c0fcac8defe36a116fdd6792e071f011a`
  — CI #41671944679 passed.
- Parser block-body cleanup: `21dd7ca4db718ee31416e45319d88ffce9c950c3`
  — CI #41671995919 passed unit tests, APK assembly, and artifact upload.

### Remaining protocol decisions

COSE_Key serialization, canonical key ID, DER-to-COSE signature conversion,
low-S policy, cross-language vectors, maximum request lifetime, clock skew,
distributed replay/freshness, trust ceremony, revocation, and recovery remain
open. The local custom format is still not a production protocol.

## 2026-11-03 — Protocol profile research and handover refresh

### Standards review

- Confirmed RFC 9864 (October 2025) registers ESP256 as COSE algorithm -9,
  fully specifying ECDSA with P-256 and SHA-256, and marks polymorphic COSE
  ES256 (-7) deprecated.
- Confirmed RFC 9053 encodes ECDSA signatures as fixed-width R || S, each
  coordinate padded to the curve byte width (32 bytes for P-256).
- Confirmed RFC 9052 COSE_Sign1 signs the Sig_structure with context
  "Signature1", protected-header bytes, external AAD, and payload.
- Confirmed RFC 9053 requires EC2/P-256 key type/curve consistency.
- Confirmed RFC 8949 core deterministic CBOR uses preferred serialization,
  forbids indefinite-length items, and sorts map keys by bytewise
  lexicographic order of deterministic encodings.

### Documentation work

- Updated ADR 0001 to cite RFC 9864 and distinguish ESP256 from deprecated
  polymorphic ES256.
- Added ADR 0003 as a draft v2 COSE profile, with explicit proposals for
  key encoding, key IDs, protected headers, external AAD, signature
  conversion, and migration boundaries.
- Refreshed roadmap, handover, and project status to reflect the verified
  CI state and current source/documentation distinction.
- Corrected the stale literal "\\n" formatting defect in the roadmap.

### Verification

Documentation changes were committed as a cohesive update in
`be4a85cd7d2b357e3fb356c2834d94491c59db95`. CI must pass on that commit
before this documentation package is considered verified. No cryptographic protocol implementation or authorization/
networking behavior was changed in this work package.


## 2026-11-03 — COSE v2 primitive known-answer fixture

### Work completed

- Added `docs/architecture/decisions/vectors/cose-v2-primitive-kat-0001.md`.
- Fixture covers deterministic CBOR COSE_Key bytes, v2 key-ID derivation,
  protected headers, artifact-specific external AAD, COSE Sig_structure,
  SHA-256 digest, P-256 ECDSA R||S, proposed low-S normalization, and complete
  tagged COSE_Sign1 encoding.
- Uses the deliberately public private scalar 1 only as a reproducible
  mathematical test fixture; explicitly prohibited for any device identity.
- Generated an RFC 6979 HMAC-SHA-256 deterministic signature and verified it
  against the exact Sig_structure using an independent cryptographic library.

### Verification limits

This is one primitive vector, not the four final artifact vectors and not
cross-implementation interoperability evidence. No Android source code or
runtime behavior was changed. The next gates remain independent reproduction,
negative-vector corpus, Android Keystore instrumentation, and final review of
payload/time/replay/authority lifecycle semantics.

### Commit

- Vector fixture commit: `ba150159ca8b1bb10412345caa0fd78b596bdfe8`.
- Documentation synchronization and CI verification are pending.


## 2026-11-03 — COSE v2 schema parity review

### Work completed

- Added ADR 0004 to compare all four v1 signed artifacts with the draft v2
  requirements before assigning CBOR labels.
- Identified a concrete parity omission: v1 ApplicantAcceptance carries the
  applicant public key, while the initial ADR 0003 acceptance field list did
  not mention it.
- Updated ADR 0003 to require explicit review and preservation of the
  applicant public COSE_Key unless a separately reviewed decision removes it.
- Recorded that exact-decision embedding and digest binding need a deliberate
  choice; a digest cannot be introduced without fixing its algorithm and
  canonical input bytes.

### Verification limits

No Kotlin source, runtime, persistence schema, transport, or authorization
behavior changed. The current GitHub combined-status endpoint reports no
status entries for the latest documentation commit; CI completion is
therefore not confirmed. The schema remains unapproved pending direct source
model/codec inspection and independent vectors.

### Commits

- ADR 0004: 10e493a6aec11032a8110c3a9c548d15d2c637fe
- ADR 0003 parity correction: 63c722224ad1d94244b8824a38c1b3ec1adaa7c9


## 2026-11-03 — Source-backed v1 enrollment field inventory

### Work completed

- Inspected the actual Kotlin models and transfer codecs for all four
  enrollment artifacts, plus DevicePublicIdentity and FamilyRole.
- Added ADR 0005 with source-backed fields, current constraints, binary/text
  envelope caps, signed-vs-transfer-only metadata, and migration observations.
- Confirmed that FMER1 carries identity creation time and X.509 public key
  outside the proof's signed semantic payload; proof nonce is exactly 32 bytes.
- Confirmed FMOT1 signs owner public-key bytes; FMOD1 binds family/request/
  applicant/owner/outcome/time; FMJA1 signs the exact encoded FMOD1 decision,
  applicant key ID, applicant public key, and acceptance time.
- Recorded the mismatch between String character limits and UTF-8 byte
  limits, and that all current timestamps are epoch milliseconds with only
  non-negative checks and no upper bound.

### Verification limits

No runtime or wire implementation changed. The inventory is documentation
based on the inspected main-branch Kotlin sources; it does not approve CBOR
labels, a v2 time policy, or a key migration. CI status for the latest commit
has not yet been confirmed.

### Commit

- ADR 0005: f784a42afc29c57b8d9ac829ab5755cd998d7521


## 2026-11-03 — v2 time and text semantics proposal

### Work completed

- Re-inspected v1 applicant proof signing/verification, acceptance verification,
  codec UTF-8 handling, domain request constraints, and Room nonce consumption.
- Added ADR 0006 as a proposal covering epoch-millisecond bounds, validity
  interval semantics, decision/acceptance ordering, strict Unicode encoding,
  byte-based limits, and identifier-profile review.
- Recorded an encoder-side Unicode edge case: malformed UTF-16 input is not
  explicitly rejected before Kotlin UTF-8 conversion, even though decoders
  reject malformed UTF-8.
- Kept numeric TTL/skew values and all protocol schema choices unapproved
  pending product/security review and identifier-generator inventory.

### Verification limits

Documentation only; no runtime or v1 behavior changed. No local tests were
run. CI for this and subsequent documentation commits remains unconfirmed
until a matching workflow result is observed.

### Commit

- ADR 0006: ba7543def504bd7157cd1617c9fb96b5a2e730ae


## 2026-11-03 — Signed event time versus local receipt time

### Work completed

- Inspected proof acceptance, nonce persistence, owner decision import, and
  owner-side finalization services against the v1 verifiers.
- Confirmed that `receivedAtEpochMillis` is assigned by the receiving
  installation and atomically accompanies local nonce consumption; it is not
  covered by the applicant signature.
- Confirmed owner decision import separately records local
  `recordedAtEpochMillis`.
- Identified an important v1 lifecycle behavior: decision and acceptance
  signed timestamps must fall within the request interval and not exceed
  verifier time, but the verifier does not require the current receipt time
  itself to be before expiry. Thus an event signed before expiry can be
  delivered after expiry while its pending record remains.
- Updated ADR 0006 to require an explicit v2 choice between event-time expiry
  and receipt-time expiry, and to preserve local receipt metadata as distinct
  from signed event claims.

### Verification limits

Documentation only. No runtime behavior changed; no local tests were run.
CI for the documentation commit is unconfirmed.

### Commit

- ADR 0006 clarification: ec33dae03dd6d5e331a8af69fb67e317b88240c2


## 2026-11-03 — Pending-request expiry lifecycle audit

### Work completed

- Inspected the Room DAO transaction implementations, not just the domain
  services.
- Confirmed expired nonce rows are pruned during new nonce consumption, but
  pending enrollment rows have no corresponding expiry cleanup query.
- Confirmed owner finalization validates the applicant-signed acceptance
  timestamp against request expiry, but does not compare the actual receive
  time to expiry. A still-pending owner-side row can therefore remain
  finalizable after expiry if the acceptance claims an in-window timestamp.
- Extended ADR 0006 with this persistence-level lifecycle gap and explicit
  requirements for pending-row expiration and post-expiry eligibility tests.

### Verification limits

This is a source audit and documentation change, not a runtime fix. No local
tests were run. CI for these documentation commits remains unconfirmed.

### Commit

- ADR 0006 lifecycle clarification: d8cd41c265e0602e164da7a39f1ec5e184d6994d


## 2026-11-03 — Cross-device enrollment lifecycle audit

### Work completed

- Traced the actual Compose owner/applicant actions, decision and acceptance
  services, repository implementations, Room transactions, and unit tests.
- Resolved an apparent contradiction: applicant-side FMOD1 import deletes
  only the applicant installation's pending row; owner-side FMJA1 finalization
  uses a separate owner-local pending row. The two stores do not synchronize.
- Found a concrete owner-inbox lifecycle gap: issuing FMOD1 does not persist
  an owner-side decision or update the owner pending row. Rejected requests
  therefore remain displayed as awaiting owner review; approved requests
  also remain indistinguishable from unreviewed requests until finalization.
- Confirmed pending-row expiry cleanup is absent, while nonce cleanup exists.
- Added ADR 0007 with the cross-device state trace, source-backed gap,
  design constraints, and required integration/instrumentation test matrix.

### Verification limits

Documentation-only audit. No Kotlin, Room schema, UI, or runtime behavior
changed. No local tests were run. The current CI workflow does not run Android
instrumentation tests. CI for this documentation commit must be checked
separately and is not assumed to have passed.


## 2026-11-03 — Owner-side decision persistence design

- Inspected the current Room schema and repository semantics. The existing
  `enrollment_decisions` table is used by applicant-side decision acceptance;
  it is not an owner-side issuance ledger.
- Confirmed the owner Compose action signs FMOD1 into transient UI state and
  has no durable owner-side issuance operation.
- Added ADR 0008 proposing a separate owner-issued decision ledger, explicit
  inbox lifecycle states, exact-artifact retention, atomic persistence,
  conflict/replay behavior, and fail-closed matching during FMJA1 finalization.
- Expiry policy remains deliberately unresolved per ADR 0006. No runtime or
  schema changes were made pending review of the state and timing semantics.
- No local tests were run; CI status is checked independently.


## 2026-11-03 — Room migration and instrumentation coverage plan

### Work completed

- Re-inspected `FamilyMeshDatabase`, its entity/DAO definitions, all
  registered migrations, the app instrumentation configuration, storage
  module dependencies, and the GitHub Actions workflow.
- Confirmed the database is schema version 7 with a continuous migration
  chain from 1 → 7.
- Confirmed CI currently runs JVM unit tests and debug APK assembly only;
  it does not execute Android instrumentation tests. Room schema export is
  disabled, and the storage module has no dedicated migration-test setup.
- Added ADR 0009 with an additive 7 → 8 migration strategy for a future
  owner-issued decision ledger, historical migration fixture requirements,
  SQLite transaction/rollback/concurrency coverage, and a separate emulator
  CI job proposal.
- Kept this as a test/design plan: no database schema, runtime, expiry
  semantics, or cryptographic behavior changed.

### Verification

- ADR 0009 commit: `96e902f4b869b279dad7928a2e57b92688bfe439`.
- Prior ADR 0008, Work Log, and Project Status CI runs were checked and
  completed successfully.
- No local tests were run for this documentation-only change. CI for ADR
  0009 must be checked separately; the existing workflow does not execute
  instrumentation tests.

### Next action

Resolve the expiry policy in ADR 0006 and review ADR 0008's owner-ledger
semantics before implementing schema version 8. In parallel, add the
instrumentation test infrastructure as a separately reviewable CI change.


## 2026-11-03 — Expiry semantics review clarification

### Work completed

- Corrected the malformed literal newline sequences in ADR 0006's T3
  signed-event versus local-receipt section.
- Added a structured comparison of owner-receipt-deadline and signed-event-
  deadline policies, including offline-delivery tradeoffs, clock assumptions,
  required product/security inputs, and implementation invariants.
- Explicitly kept numeric TTL, skew, grace period, cleanup, and EXPIRED-state
  behavior undecided. No v1 runtime behavior was changed.

### Verification

- ADR 0006 clarification commit: `e72009183eaebf8bbcf75ebb0af3828b882899c0`.
- The ADR 0009 and Work Log CI runs completed successfully:
  #41678430461 and #41678451624.
- No local tests were run; this is a documentation-only change.
- CI for the ADR 0006 clarification must be checked separately.

### Next action

Obtain product/security answers to the five questions in ADR 0006 before
selecting expiry semantics. Then implement owner-ledger persistence and
Room instrumentation in separately reviewable changes.


## 2026-11-03 — Enrollment clock trust-boundary audit

### Work completed

- Added ADR 0010 after tracing all three time-accepting enrollment services to their current Compose call sites.
- Confirmed proof receipt, owner-decision import, and owner-side finalization receive `System.currentTimeMillis().coerceAtLeast(0L)` from the UI.
- Confirmed the service APIs themselves accept caller-supplied `nowEpochMillis`; they do not independently acquire or authenticate the time source.
- Distinguished this caller-controlled wall-clock boundary from signed event timestamps and local receipt/recording timestamps.
- Documented clock rollback/forward implications and implementation/test requirements without changing runtime behavior.

### Verification

- ADR 0006 clarification CI #41680089589: success.
- Work Log CI #41680127933: success.
- ADR 0010 commit: `0d7271217f308d7f854555bc7b5871b5628550a8`.
- No runtime or database changes; no local tests run for this documentation-only audit.

### Next action

Resolve ADR 0006's expiry policy and threat model before centralizing production clock acquisition or changing finalization behavior. Review ADR 0008/0009 before any owner-ledger schema implementation.


## 2026-11-03 — Finalization replay exactness audit

### Work completed

- Added ADR 0011 after tracing the already-finalized fast path through the identity service and Room repository.
- Confirmed the fast path returns `ALREADY_FINALIZED` from applicant key ID plus stored acceptance-signature bytes, before re-verifying the complete FMJA1 artifact.
- Confirmed the current stored membership record does not retain the exact FMJA1 artifact or a digest of its complete signed payload.
- Identified a result-integrity gap: a modified envelope retaining the same key ID and signature bytes can be reported as an already-finalized replay. This does not create a second membership row, but it is not proof of exact replay.
- Specified additive replay-identity persistence, legacy-row behavior, and unit/Room test coverage. No runtime or schema changes were made.

### Verification

- ADR 0011 commit: `ede1f826b2a612e32173dc8050b34f7ea6766770`.
- Documentation-only change; CI pending. No local tests run.

### Next action

Review the exact-replay compatibility policy for existing finalized rows, then coordinate any replay-identity column with ADR 0008/0009's owner-ledger migration. Keep expiry-policy work separate until ADR 0006 is accepted.


## 2026-11-03 — Unified Room v7-to-v8 enrollment persistence design

### Work completed

- Added ADR 0012 to coordinate the proposed owner-issued decision ledger and exact FMJA1 replay identity in one additive Room 7 → 8 migration.
- Verified the FMJA1 codec deterministically re-encodes decoded acceptances and rejects non-canonical Base64URL and trailing payload bytes.
- Specified a domain-separated SHA-256 digest over the complete canonical FMJA1 text, including nested FMOD1, applicant key identity/public key, accepted time, and signature.
- Specified NULL replay digests for migrated v7 rows; legacy artifacts cannot be reconstructed from the fields currently stored and must not be represented as exact replays.
- Linked ADR 0012 from ADR 0009. No runtime, schema, protocol, or expiry-policy changes were made.

### Verification

- Source audit covered `EnrollmentFinalizationService`, `RoomEnrollmentFinalizationRepository`, `FamilyMeshDatabase`, `EnrollmentFinalizationRepository`, and `EnrollmentAcceptance`.
- ADR 0011's four Android CI runs completed successfully. ADR 0012 and this log update require their own CI runs.
- Documentation-only changes; no local tests run.

### Next action

Review/approve ADR 0008 owner-ledger semantics and ADR 0012 migration/legacy replay behavior before any schema implementation. Keep ADR 0006 expiry policy separate.


## 2026-11-03 — Owner decision issuance consistency audit

### Work completed

- Added ADR 0013 after tracing the owner Compose approve/reject actions, applicant-side decision acceptance transaction, and owner-side FMJA1 finalization service.
- Confirmed owner issuance currently signs and displays FMOD1 in transient Compose state without persisting an authoritative decision.
- Confirmed the owner can issue distinct opposite outcomes for the same still-pending request; finalization currently validates the embedded owner signature and request binding but does not compare FMOD1 with an owner-issued ledger.
- Identified the resulting consistency gap: a previously issued valid approval can still finalize while the owner request remains pending even if a later rejection was also signed. This is not a signature forgery; it is missing authoritative-decision state.
- Confirmed applicant-side decision import deletes only the applicant installation's pending row in its own transaction and does not synchronize owner-side state.
- Specified one-authoritative-artifact, idempotent re-export, conflict-on-different-issuance, exact-ledger-match-at-finalization, restart, failure, and concurrency invariants.
- No runtime, Room schema, protocol, cryptographic, or transport changes were made.

### Verification

- Reviewed `FamilyMeshHomeScreen.kt`, `EnrollmentDecisionAcceptanceService.kt`, `RoomEnrollmentDecisionRepository.kt`, `EnrollmentFinalizationService.kt`, `RoomEnrollmentFinalizationRepository.kt`, and the Room DAO transaction definitions.
- Prior ADR 0012 / ADR 0009 / status-document CI runs all succeeded. ADR 0013 and follow-up documentation CI pending.
- Documentation-only audit; no local tests run.

### Next action

Review ADR 0013 together with ADR 0008 and ADR 0012. Implement only after approval of the owner-ledger invariant and the ADR 0006 expiry policy. The implementation must enforce the invariant in Room transactions, not only in Compose UI.


## 2026-11-03 — Enrollment persistence test-coverage audit

### Work completed

- Added ADR 0014 after inspecting the current Android CI workflow, the complete repository test-source tree, identity service tests, Room DAO transactions, and storage module dependencies.
- Confirmed current CI runs unit tests and APK assembly only; it does not execute Android instrumentation or Room migration tests.
- Confirmed `:core:storage` has no test/androidTest source sets or test dependencies, and Room schema export is disabled.
- Confirmed enrollment service tests use fake repositories, so they do not validate actual SQLite rollback, uniqueness races, foreign keys, or close/reopen durability.
- Recorded a staged validation plan covering Room DAO tests, historical migration fixtures, emulator instrumentation, CI reporting, and the future ADR 0008/0012 ledger/replay cases.
- No test code, CI, runtime, schema, protocol, cryptographic, or transport changes were made.

### Verification

- Five CI runs for ADR 0013 and its coordinated documentation updates (#41689232031, #41689300728, #41689312246, #41689319946, #41689327795) completed successfully.
- ADR 0014 is documentation-only; its CI and the follow-up status-document CI runs must be checked.

### Next action

Add real Room/SQLite test infrastructure only after reviewing ADR 0014's scope and agreeing on the required Android test environment. Keep the owner-ledger implementation gated on ADR 0008/0012 approval and ADR 0006 expiry-policy resolution.


### Follow-up finding — concurrent applicant decision import

- A second pass over `EnrollmentDecisionAcceptanceService` and `EnrollmentNonceDao.persistDecision` found that the DAO's existing-row comparison includes local `recordedAtEpochMillis`, while the service's sequential replay comparison does not.
- Concurrent imports of the same signed FMOD1 with different local receipt times may therefore yield one record and one conflict. This race is not covered by current tests.
- Added the required concurrency case and design question to ADR 0014. No runtime behavior changed.


## 2026-11-03 — Initial Room DAO instrumentation baseline

### Work completed

- Added Android instrumentation configuration to `:core:storage` using the repository's existing JUnit and AndroidX test catalog entries.
- Added SQLite-backed Room instrumentation tests for nonce replay rejection, applicant decision persistence/idempotent replay/conflict, and owner finalization/idempotent replay/conflict.
- Added a dedicated emulator-backed `storage-instrumentation` CI job, separate from unit tests and APK assembly, with reports uploaded even on failure.
- The tests use an in-memory Room database and exercise the actual DAO transaction implementations rather than fake repositories.
- This is an initial transaction baseline only; historical migration fixtures, injected rollback failures, concurrent import races, and close/reopen durability remain outstanding.
- No production runtime, database schema, protocol, cryptographic, or transport behavior changed.

### Verification

- Storage Gradle configuration commit: `3b38a2a1a685cc77324520cf9b010614039f440a`.
- Instrumentation CI workflow commit: `e94f00e98443780c55e2e15959c94fc07b0bf86f`.
- DAO instrumentation tests commit: `5868c4a098707548321aee53519dec8fe6efad10`.
- CI runs #41691001137, #41691009090, and #41691021028 were queued/in progress at the time of this log update.

### Next action

Resolve any compile/emulator failures from the first instrumentation run. Then add historical migration fixtures and deterministic race/rollback/reopen tests before considering the suite sufficient for the ADR 0008/0012 schema work.


### Follow-up test expansion

- Extended the Room instrumentation suite with a transaction rollback case: a duplicate pending-request insert must roll back the preceding nonce insert, allowing the same nonce digest to be retried for a different request.
- Added a file-backed close/reopen test verifying pending enrollment and nonce replay state survive database recreation.
- Follow-up test commits: `0b620981aee5fc75388f5725c209c31c6ac75d68` and cleanup `b100e6e4d8ac550bdc1659ae15b136749f17a832`. The corresponding CI run is pending.


## 2026-11-04 — API 34 instrumentation failure triage and status correction

### CI evidence

- Latest source commit: `e945b8774d8d43d8426e8f2c2f4f541800d1d2cb`.
- Run #41697147520: `verify` passed, including JVM unit tests, debug APK assembly, and APK artifact upload.
- `storage-instrumentation` failed before the Gradle command ran. API 34 / Google APIs / x86_64 / Pixel 2 / SwiftShader did not reach `sys.boot_completed=1`; the action timed out after its 600-second boot window.
- The runner log repeatedly reports ADB exit code 1 while polling the emulator. No connected Android test report exists, so this run gives no evidence about the six Room tests themselves.
- Earlier API 34 run #41696869594 failed at the same boot boundary. Run #41697076341 was cancelled as a newer push started; this does not establish a failure of the concurrency configuration.

### Test inventory correction

The instrumentation source now contains six DAO tests. The sixth test, `sqliteConstraints_enforceDeviceUniquenessAndFamilyCascade`, exercises the unique authenticated-device key constraint and family-delete cascade for pending and authenticated-device rows. It remains unexecuted due to emulator infrastructure failure.

### Documentation

- Updated `PROJECT_STATUS.md` to distinguish successful JVM/build verification from unverified emulator instrumentation.
- Updated ADR 0014 with the API 34 failure evidence and the six-test inventory.
- No production runtime, Room schema, protocol, crypto, or transport behavior changed.

### Next action

Resolve emulator startup independently of test assertions, then run `:core:storage:connectedDebugAndroidTest` and inspect the actual SQLite test results. Do not mark instrumentation as passed until a completed run executes all six tests.


## 2026-11-04 — Room instrumentation passes and schema export recovered

- Run #41813611838 / #172 at commit `668542632261dac50d98915e76765a5125a4c76f` passed both jobs. The emulator report confirms all six DAO instrumentation tests executed: 6/6, 0 skipped, 0 failed.
- The prior run failed because the instrumentation APK did not include `androidx.test.runner.AndroidJUnitRunner`. Added the explicit AndroidX runner dependency to the version catalog and storage module.
- Run #41818762325 / #173 at commit `da5e86a94937fcbbc9d0a221b8a2d0c091a50358` successfully completed unit tests, APK assembly, explicit Room KSP schema generation, and schema artifact upload. Instrumentation was still running at the time of this log update.
- Downloaded and inspected artifact #13316525198. It contains Room v7 schema JSON with identity hash `3d3bfeb59dfda625d9f6664d1c39765b`, eight entities, and the authenticated-device unique index. The artifact path is `com.familymesh.core.storage.family.FamilyMeshDatabase/7.json`.
- The schema snapshot is current v7 metadata, not a historical migration fixture. No migration from versions 1–6 is claimed as validated.
- Next: finish checking run #173 instrumentation; preserve this v7 schema as a reviewed baseline if appropriate; derive real historical v1–v6 fixtures from reproducible historical builds before adding migration assertions.


## 2026-11-04 — API 34 Room suite green; transient emulator boot failure retried

### Verified work

- Run #41818762325 (#173), source commit `da5e86a94937fcbbc9d0a221b8a2d0c091a50358`, completed both `verify` and `storage-instrumentation` successfully.
- Downloaded instrumentation artifact #13317910182 and inspected its JUnit XML: `tests=6`, `failures=0`, `errors=0`, `skipped=0`; all six DAO tests executed on API 34. XML test-suite time: 72.646 seconds.
- The run also uploaded the current Room v7 schema snapshot and debug APK.
- The historical export workflow `.github/workflows/room-historical-schemas.yml` is present on main, with one pinned historical source commit per Room version 1–7. It remains a manual `workflow_dispatch` workflow and has not yet been run.

### CI failure triage and action

- Run #41819471027 (#175), commit `b0879b22cf97295109a35c5388c43feb0105a346`, passed the complete `verify` job, including unit tests, APK assembly, KSP schema generation, and schema artifact upload.
- Its instrumentation job failed before Gradle started: the emulator did not reach `sys.boot_completed` within the configured 600-second startup window. No tests ran and no JUnit report was produced; this is an emulator startup failure, not a DAO assertion failure.
- Re-ran only the failed instrumentation job through GitHub Actions. The retry was in progress at the time of this update. Do not mark run #175 green until the retry completes successfully.

### Remaining work

1. Execute the historical schema export workflow for Room v1–v7 and inspect the actual JSON outputs before checking fixtures into the repository.
2. Add `MigrationTestHelper` coverage for every supported migration path using those generated historical schemas.
3. Add deterministic SQLite concurrency coverage for the already documented applicant same-artifact/local-receipt-time race; do not alter behavior until its semantics are approved.
4. Keep owner-ledger and exact FMJA1 replay schema/runtime changes blocked on their existing ADR approvals.

No runtime, Room entity, schema version, protocol, cryptography, expiry-policy, or transport behavior changed.


## 2026-11-04 — run #176 full CI and Room instrumentation verified

- Refreshed run [#41828148184](https://github.com/Mzarmehi1390/FamilyMesh/actions/runs/41828148184) on commit `f2b2988b0a4ffd83784cd3f87b2f2c0fd2a0e082`: both `verify` and `storage-instrumentation` completed successfully.
- Downloaded instrumentation artifact #13325065058 and parsed `TEST-emulator-5554 - 14-_core_storage-.xml`.
- JUnit result: suite `EnrollmentNonceDaoInstrumentedTest`, API 34 emulator, `tests=6`, `failures=0`, `errors=0`, `skipped=0`, suite time 129.86 seconds.
- Confirmed the six executed cases: SQLite uniqueness/family cascade; atomic nonce replay rejection; idempotent owner finalization/conflicting replay; nonce rollback on pending-insert failure; file-backed database reopen durability; and atomic applicant decision persistence.
- This independently closes the immediate emulator retry question: run #175's startup timeout was transient, while run #176 executed the complete suite successfully.
- Migration correctness is still **not** verified: the historical v1–v7 export workflow remains manual and no historical JSON fixtures have been inspected or committed.
- No production runtime, Room entity/schema version, protocol, cryptography, expiry policy, or transport behavior changed.


## 2026-11-04 — Historical Room schema artifacts downloaded and audited

### Work completed

- Downloaded all seven Room schema artifacts from workflow run #41864521401 (artifact IDs 13341926797, 13341822088, 13341247536, 13341317491, 13341438385, 13340463912, and 13341692379).
- Parsed each JSON document and verified its declared version (1–7), identity hash, and entity count. Inspected all entity columns, SQLite affinities, nullability, primary keys, indices, and foreign keys.
- Confirmed entity progression: family spaces/members; nonce table; pending enrollment table; initial owner trust; trusted initial owner; applicant decision; authenticated device.
- Cross-checked exported metadata against current migration SQL and entity definitions. The v5 trusted_initial_owners table intentionally has no foreign key, consistent with the historical entity.
- Added `docs/architecture/room-historical-schema-audit.md` documenting artifact provenance, hashes, schema structure, source consistency, and validation limits.

### Verification and limitations

- All seven ZIPs downloaded and opened successfully; all seven JSON files parsed successfully and declared the expected version.
- This validates authentic exported schema snapshots and source-level shape consistency only. No SQLite migration test, MigrationTestHelper run, or row-preservation assertion has yet been executed.
- Room remains version 7. No runtime, database schema, protocol, crypto, expiry, or transport behavior changed.
- No local Gradle/Android tests were run in this session.

### Next exact action

Refresh run #41864521401 job conclusions. Check the seven authentic JSON files into `core/storage/schemas/com.familymesh.core.storage.family.FamilyMeshDatabase/`, add MigrationTestHelper coverage for all supported start versions 1–7 with representative data and post-migration constraints, and run the tests on API 34.



## 2026-12-09 — Messaging foundation implemented (ADR 0015)

### Baseline

- Branch: `main`
- Baseline commit: `968b580` (Room migration preservation assertions)
- Baseline CI: the last verified full run remains #176 for an earlier commit;
  no run is claimed for this increment.

### Decision

- The project owner reopened the messaging-scope gates and instructed the
  implementation to proceed with pairwise end-to-end message encryption and
  serverless transport. The decision and its explicit non-claims are recorded
  in ADR 0015. Enrollment persistence gates (ADR 0008/0012) and ADR 0006
  expiry decisions stay open.

### Work completed

- Added `:core:crypto`: `HkdfSha256`, `ConversationKeyDeriver` with
  `ConversationKeyDeriverTest`, `AesGcmContentCipher` with
  `MessageContentException`, `DeviceAgreementKeyManager` plus
  `AndroidKeystoreAgreementKeyManager` (P-256, `PURPOSE_AGREE_KEY`),
  `AgreementKeyFingerprint`, `SignedAgreementKeyBinding` with issuer and
  verifier, `SealedMessage` with the `FMM1.` codec, and
  `MessageCipherSuite`.
- Added `:core:transport`: `MeshFrame`, `MeshFrameCodec`,
  `MeshFrameAssembler`, the `MeshTransport` contract with
  `MeshTransportState`, `MeshPeer`, `MeshInboundPayload`, and
  `MeshSendResult`, and `LoopbackMeshTransport`.
- Added pairwise conversation, message, delivery-state, and
  `MessagingRepository` contracts under `:core:common`.
- Made `CanonicalBase64Url` and `P256PublicKeyParser` public so the crypto
  module reuses the existing canonical-encoding and P-256-only rules instead
  of adding a second convention.
- Added `docs/architecture/messaging.md` and ADR 0015, and updated the
  README, roadmap, architecture overview, project status, and handover.

### Tests added

- RFC 5869 Appendix A.1 and A.3 HKDF known-answer vectors.
- Conversation-key symmetry, family/peer/secret domain separation, key size,
  and defensive-copy behavior.
- AES-GCM round trip, associated-data tamper, ciphertext tamper, wrong key,
  and invalid key/nonce/ciphertext sizes.
- `FMM1.` round trip, canonical Base64URL rejection, wrong prefix, truncated
  payload, trailing data, and invalid nonce length.
- Seal/open round trip, changed-header and changed-sender authentication
  failure, wrong-recipient refusal, and empty plaintext refusal.
- Signed agreement-key binding verification, another-signing-key rejection,
  changed agreement key ID, and malformed signing key.
- Frame fragmentation, reassembly, duplicate chunk, changed chunk count,
  another transfer, unknown version, trailing data, and oversized payload.
- Loopback transport fragmented delivery, peer reporting, unknown peer,
  stopped state, and oversized payload.

### Limitations and next exact action

- No chat UI, no Room conversation/message tables (schema remains v7), no BLE
  or Wi-Fi Direct radio, no relay, no ratchet or forward secrecy, no key
  rotation on membership change, no verified membership resolver, no
  revocation, no recovery.
- Keystore ECDH is not verified on a device; it fails closed with typed
  errors.
- Next exact action: create a branch, run `gradle testDebugUnitTest` and
  `gradle assembleDebug` on CI, fix any compile or test failure, then
  implement the BLE transport and the Room message store behind the new
  contracts.



## 2026-12-09 — Message store and pipeline implemented (ADR 0016)

### Work completed

- Bumped Room to version 8 with an additive migration adding `conversations`,
  `chat_messages`, and `peer_agreement_keys`, plus `MessagingDao`,
  `RoomMessagingRepository`, and `RoomPeerAgreementKeyRepository`.
- Added `:core:messaging` with `MessageSendService`, `MessageReceiveService`,
  `AgreementKeyAcceptanceService`, and `MessageAcceptancePolicy`, and wired
  the crypto, storage, messaging, and agreement-key singletons into Koin.
- Changed `MeshTransport.observeInbound` to promise one complete payload per
  transfer and made the loopback transport reassemble frames internally.
- Added `MessagingDaoInstrumentedTest` and extended
  `FamilyMeshMigrationInstrumentedTest` to cover start versions `1..8`, the
  new indices, and cascades.
- Added ADR 0016, extended the messaging architecture document, and updated
  the README, roadmap, project status, and handover.

### Tests added

- Acceptance-policy window boundaries and negative timestamps.
- Full pipeline: seal, frame, transfer, reassemble, decode, authenticate,
  store, with the decrypted body asserted.
- Replay refusal, unknown peer, stale send time, and wrong recipient.
- Offline send leaving a `QUEUED` row.
- Messaging DAO: conversation stability per peer, message-ID dedupe, delivery
  state updates, agreement-key conflict, and family/conversation cascades.

### Limitations and next exact action

- No chat UI, no radio transport, no retry worker, no membership resolver,
  no invitations, removal, revocation, recovery, or ratchet.
- No CI or emulator run has executed for this increment; the v8 schema
  fixture is generated by KSP in CI before instrumentation.
- Next exact action: implement the BLE transport behind `MeshTransport`,
  register the send/receive services in Koin, add the conversation list and
  chat screen, then verify the whole path on CI and on an emulator.


## 2026-12-09 — BLE transport and agreement-key exchange implemented (ADR 0017)

### Work completed

- Added `BleMeshTransport`: one GATT service (readable identity
  characteristic, writable inbound characteristic), BLE advertising,
  scanning, client connection per discovered peer, link registration under
  the read device key ID, serialized writes with a timeout, and fail-closed
  state when permissions or the adapter are missing.
- Added `BleLinkCodec` and `BleLinkFrame` to carry the claimed sender
  device key ID with each chunk; the claim stays untrusted.
- Added `AgreementKeyBindingTextCodec` (`FMAB1.`) for out-of-band sharing of
  a signed agreement-key binding.
- Declared `BLUETOOTH_SCAN` (`neverForLocation`), `BLUETOOTH_ADVERTISE`,
  `BLUETOOTH_CONNECT`, and a non-required `bluetooth_le` feature.
- Added ADR 0017 and updated the README, roadmap, project status, and
  handover.

### Tests added

- Link-claim round trip, Persian peer identity, unsupported version,
  truncation, trailing bytes, and invalid identity length.
- `FMAB1.` round trip with verification against the signing key.

### Limitations and next exact action

- BLE has not run on a device or emulator; discovery ordering, MTU,
  serialization, and permissions remain unverified.
- No Wi-Fi Direct link, chat UI, retry worker, membership resolver,
  invitations, removal, revocation, recovery, or ratchet.
- Next exact action: add the mesh runtime and chat screen (peer selection,
  agreement-key exchange, conversation list, send box), request Bluetooth
  permissions at the UI boundary, then verify the pipeline on an emulator and
  between two devices.


## 2026-12-09 — Chat screen and mesh runtime

### Work completed

- Added `MeshRuntime`: the single BLE transport of the installation, created
  after the device identity exists, with the send and receive services built
  over it.
- Added `FamilyMeshApp` as the activity root: setup/enrollment screen by
  default, one button to the chat screen.
- Added `FamilyMeshMessagingScreen`: Bluetooth permission request and radio
  state, family selection, authenticated-device list, own agreement-key
  creation with an `FMAB1.` copy box, peer `FMAB1.` import verified against
  the peer signing key, conversation message list, and a send box reporting
  `SENT`, `QUEUED`, or a refusal. Inbound transfers are handed to the receive
  service for the selected family.
- Registered `MeshRuntime` in Koin and added the crypto, transport, and
  messaging modules to the app dependency graph.

### Tests added

- None. The new code is UI and wiring; there is no unit-testable seam beyond
  the already tested services and transport.

### Limitations and next exact action

- Nothing has run: no CI, no emulator, no device. UI state handling, the
  permission flow, GATT, and the two-device exchange remain unverified.
- No Wi-Fi Direct link, retry worker, delivery-status surface, membership
  resolver, invitations, removal, revocation, recovery, or ratchet.
- Next exact action: add a queued-message retry worker and a delivery-status
  surface, then verify the whole path on CI, on an emulator, and between two
  devices.


## 2026-12-09 — First CI run, queued flush, and device-local resolver

### CI evidence

- Pushed the messaging foundation as `86d4e26`. The `verify` job failed at
  `:core:transport:compileDebugKotlin` with unresolved `BluetoothLeScanner`
  and `BluetoothLeAdvertiser`; both types live in `android.bluetooth.le`, not
  `android.bluetooth`. Fixed in `52852b8`. The rerun and the emulator job are
  still in flight.

### Work completed

- `MessageSendService.resend` re-seals one stored message with its existing
  message ID and time, so a retry cannot create a duplicate on the receiver.
- `MessageDeliveryService.flush` re-offers queued messages in order, stops at
  the first message the transport cannot accept, and reports sent, failed,
  and remaining counts. The chat screen shows the queued count and a retry
  button.
- `LocalAuthenticatedMembershipResolver` and ADR 0018: resolves the pinned
  owner and finalized authenticated devices from this database only, fails
  closed on unknown input, and is wired to `FamilyAuthorizationService`.
- Added `MessagingDao` lookup by family and device key, and a
  `findQueuedMessages` contract and query.
- Added instrumentation coverage for the resolver and unit coverage for the
  flush path.

### Limitations and next exact action

- BLE, the chat screen, and the resolver have not run on a device; the
  emulator job result is pending.
- The resolver is a device-local view and no UI action enforces it yet.
- No Wi-Fi Direct link, acknowledgement envelope, background retry worker,
  invitations, removal, revocation, recovery, or ratchet.
- Next exact action: read the rerun and emulator results, fix what they
  report, then implement Wi-Fi Direct and the invitation lifecycle on top of
  the resolver.


## 2026-12-09 — Invitation lifecycle domain (ADR 0019)

### Work completed

- Added `FamilyInvitation`, `InvitationState`, `InvitationLifecyclePolicy`,
  typed invitation exceptions, and the `InvitationRepository` contract.
- Expiry is computed from the caller's clock at use time, so no background
  job is needed; a skewed clock can only refuse earlier.
- Redemption is single use and terminal, and it records the redeeming device
  key ID and time; an inconsistent record is rejected at construction.
- Added ADR 0019 and updated the roadmap, project status, and handover.

### Tests added

- Redeemable window, single redemption, second-redemption refusal, expiry,
  revocation, refusal to revoke an expired or redeemed invitation, a negative
  clock, and inconsistent records.

### Limitations and next exact action

- No persistence, text encoding, redemption UI, or enrollment hand-off yet.
- No device removal, revocation propagation, ownership transfer, or recovery.
- Next exact action: add Room v9 invitation persistence with an atomic
  redemption and migration tests, then encode invitation text and connect a
  redemption to an enrollment request.


## 2026-12-09 — Invitation persistence and BLE advertise fix

### CI evidence

- Push `8372d8e` still failed `verify` at
  `:core:transport:compileDebugKotlin`: `BluetoothLeAdvertiser.startAdvertising`
  returns nothing, so `!startAdvertising(...)` does not compile. The transport
  now treats an immediate exception as a refusal and observes
  `AdvertiseCallback.onStartFailure` for the asynchronous case.
- The emulator job for the previous run did not produce a result before being
  superseded; the workflow now cancels superseded runs so `verify` is not
  blocked behind a stuck emulator boot.

### Work completed

- Room version 9 adds `family_invitations` with an additive `8 → 9`
  migration and an index on `(familySpaceId, createdAtEpochMillis)`.
- `InvitationDao.redeemInvitation` re-reads the row inside one transaction,
  applies the lifecycle policy, and updates only while the state is
  `PENDING`; `revokeInvitation` follows the same rule.
- `RoomInvitationRepository` implements the contract, refuses a lifetime over
  seven days, and maps DAO codes to typed results. Koin registers it.
- The migration test now covers start versions `1..9` and the new table.

### Limitations and next exact action

- No invitation text encoding, redemption UI, or enrollment hand-off.
- No device removal, revocation propagation, ownership transfer, or recovery.
- Next exact action: read the latest verify and instrumentation results, fix
  what they report, then add invitation text and the redemption screen.


## 2026-12-09 — Signed invitation text, invitation screen, and two test fixes

### CI evidence

- Push `62d8bc0` compiled `:core:transport` successfully. Its `verify` job
  then failed only on `BleLinkCodecTest.rejectsTruncatedOrTrailingBytes`: a
  truncated frame surfaces as `EOFException`, not `IllegalArgumentException`.
- The same expectation error existed for a truncated `FMIV1.` text and is
  fixed before it reached CI.

### Work completed

- `SignedFamilyInvitation`, `FamilyInvitationSigner`,
  `FamilyInvitationVerifier`, and `SignedFamilyInvitationTextCodec` with ADR
  0020: the inviting device signs the family, role, window, and its own key.
- `FamilyMeshInvitationsScreen`: family and role selection, a bounded
  lifetime, creation and signing, copy, a state list, and revocation. The
  screen states that the text is unencrypted and is a bearer offer.
- `FamilyMeshApp` now hosts three screens (setup, chat, invitations) with one
  entry point each; `FamilyInvitationSigner` is registered in Koin.

### Limitations and next exact action

- No redemption flow, no enrollment hand-off, no device removal, no
  revocation propagation, no recovery.
- BLE, the chat screen, and the invitation screen still have not run on a
  device or emulator.
- Next exact action: read the verify and emulator results, fix what they
  report, then implement the invitation redemption flow that hands a verified
  invitation to an enrollment request.


## 2026-12-09 — Verify green, then local device removal

### CI evidence

- The `verify` job passed on commit `683f198` in 2m 34s: unit tests for
  `core:common`, `core:identity`, `core:crypto`, `core:transport`,
  `core:messaging`, and the app, plus `assembleDebug` and the Room schema
  snapshot upload. This is the first green verify job for the messaging
  foundation.
- The emulator job for the same commit was still running at this update; the
  new v8 and v9 migrations and the new DAO tests have not been confirmed on
  a device yet.

### Work completed

- ADR 0021 and `DeviceRemovalService`: authorization through the device-local
  resolver, protection of the pinned owner, refusal of self-removal, and
  cleanup of the device record, peer agreement key, and conversation.
- `DeviceMembershipRepository` with its Room implementation, deletion queries
  on the messaging DAO, and deletion paths on the messaging and agreement-key
  repositories.
- A removal action per authenticated device in the chat screen.
- Unit tests for owner, admin, unverified actor, protected owner,
  self-removal, missing target, and another family.

### Limitations and next exact action

- Removal is device-local; no propagation, no key rotation, no self-leave, no
  recovery.
- Next exact action: push the removal increment, read the emulator result for
  the v8 and v9 migrations, then design the invitation-onboarding ceremony
  that lets a new device verify an inviter it has never met.


## 2026-12-09 — Invitation onboarding ceremony (ADR 0022)

### CI evidence

- `verify` passed on `683f198`: every module's unit tests, `assembleDebug`,
  and the Room schema snapshot.
- `storage-instrumentation` failed before Gradle again: the `google_apis`
  API 34 emulator never reported boot within the timeout. The job now uses an
  `aosp_atd` image, which is built for CI, and keeps one retry.

### Work completed

- `SignedFamilyInvitation` now carries the inviter's P-256 signing public
  key, and the signature covers it, so a key cannot be swapped or paired with
  another device key ID.
- `FamilyInvitationVerifier.verifySelfConsistent` checks the fingerprint and
  the signature with no family record at all; `verify` additionally requires
  the embedded key to equal a trusted one.
- `InvitationAcceptanceService` accepts a text without a trusted key only
  with `requiresFingerprintConfirmation`, and returns the fingerprint for the
  out-of-band comparison. The invitation screen shows it after creation.
- ADR 0022 is accepted with the implemented and missing parts recorded.

### Limitations and next exact action

- No received-invitation table (schema v10), no redemption screen, and no
  invitation reference in the enrollment request or owner decision.
- No distributed revocation, key rotation, ownership transfer, or recovery.
- Next exact action: read the ATD instrumentation result, then add the
  received-invitation table and the redemption screen that stores a
  confirmed invitation.


## 2026-12-09 — Room tests moved to the JVM (ADR 0023)

### CI evidence

- `verify` passed again on `5ae227f`, so the removal and onboarding code
  compiles and its unit tests pass.
- `storage-instrumentation` failed on `5ae227f` after 16m23s: the emulator
  device never appeared (`device 'emulator-5554' not found`, then
  `could not connect to TCP port 5554`). This happened on `google_apis` and
  on `aosp_atd`, and before Gradle in every recent attempt. Since run #176 no
  storage test has executed.

### Work completed

- Moved `EnrollmentNonceDaoTest`, `MessagingDaoTest`, `InvitationDaoTest`,
  `LocalMembershipResolverTest`, and `FamilyMeshMigrationTest` to
  `core/storage/src/test` and switched them to Robolectric at API 34.
- Added Robolectric and `androidx.test:core` as test-only dependencies,
  enabled `unitTests.isIncludeAndroidResources`, and put the exported schema
  directory on the test classpath.
- Removed the emulator job from `android-ci.yml`, so `verify` is the only
  job and the storage tests run on every push.
- Recorded ADR 0023 with what the JVM run proves and what it does not.

### Limitations and next exact action

- Robolectric does not prove device behaviour, Keystore, BLE, or performance.
- Next exact action: read the first Robolectric run, fix any migration or
  DAO failure it reports, then add the received-invitation table (schema v10)
  with its migration test and the redemption screen.


## 2026-12-09 — Room tests green, received invitations, and delivery receipts

### CI evidence

- `verify` passed on `a137fb5` in 2m35s. This is the first run in which the
  storage tests executed: the migration test ran the real migrations from
  versions `1..10` on Robolectric's SQLite, and the DAO, resolver, and
  received-invitation tests passed.
- Fixes that got there: the historical schemas are built inside the migration
  test (the export only holds the current version), the duplicate asset copy
  was removed, and the app import of `OutlinedTextField` was added.

### Work completed

- Room v10 adds `received_invitations` with no family foreign key, plus its
  DAO and repository. Replay is idempotent and a different record conflicts.
- `InvitationOnboardingService` inspects a text, requires the typed
  fingerprint to match the signing key, and stores the record. The
  invitations screen can inspect, confirm, store, list, and delete.
- ADR 0024 and the receipt path: a content type in the authenticated `FMM1.`
  header, a bounded receipt payload, `MessageReceiptService`, receipt
  handling in the receive service, and the chat screen acknowledging every
  stored message.

### Tests added

- Received-invitation store, replay, conflict, delete, and survival of family
  deletion; onboarding acceptance, fingerprint mismatch, empty fingerprint,
  expiry, and conflict.
- Message to receipt to `DELIVERED`, and a receipt for an unknown target
  refused.

### Limitations and next exact action

- No enrollment hand-off from a stored invitation, no distributed
  revocation, no key rotation after removal, no ratchet, no WAL/power-loss
  testing, and no device run.
- Next exact action: read the receipt run, then design the enrollment
  reference that lets the owner verify an invitation at decision time.


## 2026-12-09 — Ratchet core, envelope counter, and chain persistence

### CI evidence

- `verify` passed on `ae577f2` (background retry pass) and on `48bed61`
  (sealed delivery receipts), each in about two and a half minutes.

### Work completed

- `SymmetricRatchet` with per-direction chains, message keys, chain steps,
  the 256-counter skip bound, and unit tests.
- The ratchet counter in the authenticated `FMM1.` header and associated
  data, plus `MessageCipherSuite.sealWithKey`, `openWithKey`, and
  `conversationKey` for seeding a chain.
- Room v11 `conversation_chains` with its migration, DAO, repository, and
  Robolectric tests; the migration suite now covers versions `1..11`.
- `ConversationRatchetService`: seeding, sealing, opening, advancing, the
  behind-the-chain refusal, and the fail-closed state error. Tests cover two
  devices through their chains, a message behind the chain, the skip bound,
  and independent directions.

### Limitations and next exact action

- The send, receive, and receipt services still use the static conversation
  key, so no runtime forward secrecy is claimed.
- No Diffie-Hellman ratchet, no rotation on removal, no recovery.
- Next exact action: wire the three services to the ratchet chains, with a
  pipeline test that proves a sealed message carries a counter and the
  receiver advances, then read the run.


## 2026-12-09 — Ratchet wired into send, receive, and receipts

### Work completed

- The three services take an optional `ConversationRatchetService`; the
  runtime always passes it, so the app seals and opens through the chains.
- A discarded message key returns `IncomingMessageResult.MessageKeyDiscarded`,
  and a chain-state failure returns `KeyUnavailable`; neither falls back to
  the static key.
- Koin provides `ConversationChainRepository` and `ConversationRatchetService`.
- The two failing crypto tests now advance the chain instead of assuming a
  message key comes from the counter-zero chain.

### CI evidence

- The first ratchet run failed on two crypto tests and on a messaging test
  whose `runBlocking` expression body returned the assertion value, which
  JUnit rejects; all three are fixed.
- The current run is pending.

### Limitations and next exact action

- No Diffie-Hellman ratchet, no chain rotation on removal, no recovery.
- Next exact action: read the run, then add the group rotation and the
  invitation reference in the enrollment decision.



## 2026-12-10 — Invitation claim carried in both directions

### Work completed

- ADR 0026 records why the `FMRC1.` claim could not be produced: the applicant
  kept no invitation text, and the owner held no copy of the applicant's
  signing key.
- Room version 12 adds the nullable `received_invitations.invitationText` column
  with an additive `11 → 12` migration; a pre-v12 row keeps no text and the
  issuance service refuses it with `InvitationTextMissing`.
- `ReceivedInvitation` carries the confirmed text, and
  `InvitationOnboardingService` stores the exact text it verified and confirmed.
- `SignedInvitationClaim` now carries the applicant's P-256 signing public key.
  The claim verifier requires that key's fingerprint to equal the claimed
  device key ID, that ID to equal the pending request's device key ID, and the
  signature to cover the invitation text; it takes an optional pinned applicant
  key and an optional trusted inviter key.
- `InvitationClaimIssuanceService` finds the confirmed record, decodes and
  self-verifies the stored text, requires it to match the record field by
  field, requires the invitation to be inside its window, then signs.
- The invitations screen decodes the applicant's own `FMER1.` code, refuses a
  code from another device, issues `FMRC1.` for a confirmed received
  invitation, and copies it. The home screen checks a pasted `FMRC1.` against
  the pending requests it holds.

### Verification

- `8579576` and `a0f58e9` passed `verify` (unit tests, debug APK, Room schema
  snapshot, migrations `1..11` on Robolectric).
- The new claim-issuance, claim-format, received-invitation, and `1..12`
  migration tests are written but not yet run; this increment is pending.

### Limitations and next exact action

- Still missing: the invitation reference inside the owner decision, removal
  propagation, chain rotation after removal, recovery, and a Wi-Fi Direct
  transport.
- Next exact action: read this run; if it passes, add the owner decision's
  invitation reference behind ADR 0008/0012 and the removal propagation.



## 2026-12-10 — Removal notice propagated to the remaining devices

### Work completed

- ADR 0027 records the gap: local removal left every other device believing
  the removed device was still a valid peer.
- `SignedDeviceRemovalNotice` (`FMRM1.`) is signed by the pinned initial owner
  and carries the family, the removal, the removed device, the window, and the
  owner's signing public key bound to its device key ID.
- `RemovalPropagationService` refuses on any device that is not the pinned
  owner, signs one notice per removal, and seals it separately to each
  remaining device through that device's ratchet chain. A peer without a stored
  agreement key is skipped and counted instead of blocking the others.
- `MessageContentType.REMOVAL` is appended so the serialized ordinals of
  `MESSAGE` and `RECEIPT` do not change, and `MessageReceiveService` returns
  `RemovalNoticeReceived` without storing a chat message.
- `RemovalNoticeAcceptanceService` re-checks the local family anchor, the
  notice's signature, the pinned owner and key, and the window, then runs
  `DeviceRemovalService` so authority and cleanup stay in one place. A repeated
  notice is `AlreadyRemoved`.
- The chat screen propagates after a successful removal and applies an arriving
  notice.
- CI now tees the Gradle output and echoes compiler and test failures as
  annotations, because a failed job's log is only readable when signed in.

### Verification

- The run for `c22cd3c` failed twice: `:app:compileDebugKotlin` reported a
  compilation error whose text the log did not show, and the v12 migration test
  queried `received_invitations` for start versions that predate the table.
  The migration test now guards that query.
- This increment is pending.

### Limitations and next exact action

- No removal ledger, no delivery guarantee, no rotation of keys or chains after
  a removal, and no self-leave flow.
- Next exact action: read the annotated run, fix the app compile error exactly
  as reported, then add a pipeline test that seals a notice through the ratchet
  and applies it on the receiving side.



## 2026-12-10 — Local self-leave

### Work completed

- ADR 0028 records the gap and the decision: leaving is a local deletion,
  confirmed by typing the family's name.
- `FamilySpaceRepository.deleteFamilySpace` is implemented by the Room
  repository as one row deletion, so every table that cascades from
  `family_spaces` goes with it.
- `InitialOwnerPinRepository.deleteTrustedOwner` and a matching DAO query drop
  the pin, which has no foreign key and would otherwise survive a leave and
  block pinning the family again.
- `FamilyLeaveService` deletes the family first, then the pin and the received
  invitations that name it, and reports a partial cleanup separately from a
  refused deletion.
- The chat screen has a confirmation field and a leave action, with the
  limitation stated next to it.
- `FamilyLeaveServiceTest` covers a full leave, a mismatched name, an unknown
  family, a partial cleanup, and a refused deletion.

### Verification

- `d715a38` passed `verify`: every unit test, the debug APK, and the Room
  schema snapshot, including the invitation-claim, removal-notice, and
  ratchet-sealed propagation tests.
- This increment is pending.

### Limitations and next exact action

- Leaving tells nobody: other devices keep their records until the owner
  removes the device and propagates that removal.
- Next exact action: read this run, then implement the owner decision ledger
  from ADR 0008 (schema v13) with the exact-FMJA1 replay digest.



## 2026-12-10 — Owner-issued decision ledger

### Work completed

- ADR 0029 accepts the ledger step of ADR 0008 and leaves the inbox states,
  the finalization match, and the expiry policy unaccepted.
- Room v13 adds `owner_issued_decisions` with the exact `FMOD1` text, its two
  indices, and a cascade from the family, plus `MIGRATION_12_13`.
- `OwnerDecisionLedgerRepository` and `RoomOwnerDecisionLedgerRepository` expose
  the ledger; the DAO records the first artifact in one transaction and never
  overwrites it.
- `OwnerDecisionIssuanceService` signs, records, and returns the exact artifact,
  and returns an existing artifact instead of signing a second statement.
- The home screen issues through the service for both outcomes.
- Tests: `OwnerDecisionDaoTest`, `OwnerDecisionIssuanceServiceTest`, and the
  migration test covering versions `1..13`.

### Verification

- This increment is pending.

### Limitations and next exact action

- Still missing: derived inbox states, the ledger match at finalization, the
  expiry policy, and the invitation reference in the decision.
- Next exact action: read the run, then require the owner ledger match inside
  `EnrollmentFinalizationService` and add its failing-closed tests.



## 2026-12-10 — Finalization compares the owner ledger

### Work completed

- `EnrollmentFinalizationService` requires the ledger and compares the exact
  artifact inside the acceptance with the recorded one before inserting
  membership; a missing or different record fails closed.
- `EnrollmentFinalizationOutcome` gained `OwnerDecisionNotRecorded` and
  `OwnerDecisionMismatch`, and the home screen reports both.
- `EnrollmentFinalizationServiceTest` supplies a ledger that holds the exact
  text of the decision under test, and adds the two refusal cases.
- `FamilyLeaveServiceTest` assertions were inverted twice (the confirmation
  name and the deletion expectations) and are corrected here.

### Verification

- `db89701` failed only on those two self-leave assertions; every other module
  and test in that run passed, including the Room v13 ledger.

### Limitations and next exact action

- Still missing: derived inbox states, the expiry policy, and the invitation
  reference in the decision.
- Next exact action: read this run, then derive the inbox states from the
  request, ledger, and membership records.



## 2026-12-10 — Owner inbox states

### Work completed

- `OwnerInboxService` derives `PENDING_REVIEW`, `APPROVED_WAITING_ACCEPTANCE`,
  or `REJECTED` per pending request from the owner ledger, returning the
  recorded artifact so it can be re-sent instead of signed again.
- The home screen derives the states from the observed request list, shows each
  state, and disables the decision actions for a terminal request.
- `OwnerInboxServiceTest` covers the three states and an unreadable ledger.

### Verification

- Pending with the finalization check.

### Limitations and next exact action

- `FINALIZED` is not part of this view because a finalized request leaves the
  pending list; `EXPIRED` remains blocked on the expiry policy.
- Next exact action: read the run, then decide the expiry policy, since it is
  the last open enrollment decision that a local implementation can settle.



## 2026-12-10 — Wi-Fi Direct transport

### Work completed

- ADR 0030 records the second serverless link and the shared link frame.
- `BleLinkCodec`/`BleLinkFrame` became `MeshLinkCodec`/`MeshLinkFrame` with
  the same wire bytes; the BLE transport and its test follow the rename.
- `LinkFrameStream` writes a four-byte length before each link frame and reads a
  frame only once its body has arrived, with a bounded length and a half-frame
  error.
- `WifiDirectMeshTransport` forms one Wi-Fi Direct group, listens on the group
  owner, connects as a member, announces the sender identity with one reserved
  hello frame, and carries the same `MeshFrame`s as BLE.
- `MeshRuntime` chooses the radio on its first start; the chat screen offers
  both and requests the matching permission, and the manifest declares both
  Wi-Fi permissions and optional Wi-Fi Direct hardware.
- Tests: `MeshLinkCodecTest` (renamed) and `LinkFrameStreamTest`.

### Verification

- This increment is pending.

### Limitations and next exact action

- Neither radio has run on a device; group formation, GATT MTU, and permission
  flows remain unverified.
- Next exact action: read this run, then verify one radio between two devices
  before claiming any transport works.



## 2026-12-10 — Gradle Wrapper

### Work completed

- Downloaded the Gradle 8.13 wrapper jar and scripts from the Gradle
  repository at tag `v8.13.0`, and wrote
  `gradle/wrapper/gradle-wrapper.properties` with the `gradle-8.13-bin`
  distribution.
- `Android CI` now uses `bash ./gradlew` for the three Gradle steps and lets
  `gradle/actions/setup-gradle` read the wrapper instead of installing 8.13.
- The README build section no longer asks for a separate Gradle install.

### Verification

- Pending: this run is the first one that builds through the wrapper.

### Limitations and next exact action

- The historical-schema workflow keeps installing Gradle 8.13, because it checks
  out commits from before the wrapper.
- Next exact action: read this run; if the wrapper is refused, restore the Gradle
  install step and record why.



## 2026-12-10 — Recovery defined as a composition

### Work completed

- ADR 0031 defines recovery as the owner running the existing removal,
  propagation, invitation, claim, issuance, and finalization flows in order.
- It records exactly what stays unavailable: key escrow, old-message recovery,
  message-history transfer, ownership transfer, and key rotation.
- The README and the status file now state the same definition instead of
  listing recovery as absent.

### Verification

- Documentation only; the flows it relies on are the tested ones.

### Limitations and next exact action

- A lost installation's own messages are unrecoverable by design, and an
  ownership transfer still has no approved protocol.
- Next exact action: the remaining product work is Persian/English localization
  with right-to-left review, which needs neither the protocol nor a device.



## 2026-12-10 — Explicit offline and queued indicator

### Work completed

- The chat screen now observes the transport's peer list, so it can say whether
  the selected device is online, or offline with its queued count.
- Every outgoing message already showed its delivery state; together with this
  indicator the chat screen no longer leaves "sent", "queued", and "offline"
  to be guessed from the queue button.

### Verification

- Pending: this run only has to compile the screen.

### Limitations and next exact action

- The peer list is the transport's last-seen view, so a peer that just went away
  can still appear for a moment.
- Next exact action: Persian and English resources with an RTL review, which is the
  last product item and needs no device.



## 2026-12-10 — The setup screen speaks Persian

### Work completed

- Every visible string of the setup screen was translated to Persian, so the
  first screen a user sees no longer mixes two languages. The other three
  screens were already Persian.
- Nothing else changed: the same actions, the same typed results, and the same
  local-only statements.

### Verification

- Pending: this run only has to compile the screen.

### Limitations and next exact action

- The strings are still literals in the screen, not resources, so an English
  build needs the planned resource extraction (`values/` and `values-en/`) before
  the localization item can be closed.
- Next exact action: read this run, then extract the strings into resources.



## 2026-12-10 — One radio, stated instead of switched silently

### Work completed

- `MeshRuntime.start(radio)` returns null when a transport already runs on the
  other radio, so a second tap cannot silently hand back the first radio's
  transport while the screen claims the new one started.
- `MeshRuntime.stop()` now drops the transport, the selected radio, and the four
  services, so the next start creates a transport for either radio instead of
  reusing a stopped one.
- The chat screen says which radio is already running and that the app has to be
  restarted to change it.

### Verification

- Pending: this run only has to compile the runtime and the screen.

### Limitations and next exact action

- Changing the radio still needs a restart rather than a switch; a live switch
  would have to stop the services and the message state together.
- Next exact action: read this run, then extract the UI strings into `values/`
  and `values-en/` so English can be restored.



## 2026-12-10 — The invitation screen comes from resources

### Work completed

- Every visible string of the invitation screen moved into
  `app/src/main/res/values/strings.xml` (Persian, the default) and
  `app/src/main/res/values-en/strings.xml` (English), with format arguments
  for the fingerprints, roles, and hours.
- The screen reads them through `stringResource` in layout and
  `context.getString` inside its coroutines, because a coroutine body is not a
  composable context.
- This is the first screen with both languages; the setup and chat screens still
  hold their text as literals.

### Verification

- `6129941` passed `verify`: the debug APK built and the resources compiled;
  the radio fix in `5344fc4` passed before it.

### Limitations and next exact action

- The setup and chat screens are not in resources yet, and no layout direction
  has been reviewed on an English device.
- Next exact action: move the chat screen's text into the same resources, then
  the setup screen's.



## 2026-12-10 — The chat screen comes from resources

### Work completed

- The chat screen's text moved into `values/strings.xml` and `values-en/`:
  the radio status, family and leave sections, agreement-key section, peer
  reachability, device removal and its propagation results, the queued retry,
  sending, and the per-message delivery label.
- `stringResource` is used where the text sits in the layout, and
  `context.getString` inside the coroutines that set status text, because those
  bodies are not composable scopes.
- Three of the four screens now read their text from resources; the setup screen
  still holds Latin-script Persian literals.

### Verification

- Pending: this run has to compile the screen and its resources.

### Limitations and next exact action

- The setup screen is not in resources yet, and no English layout direction has
  been reviewed.
- Next exact action: move the setup screen's text into the same resources, then
  review an English device against the Persian one.



## 2026-12-10 — Message detail in the chat

### Work completed

- Every message now shows its send time next to its direction and delivery
  state, and a copy action puts its text on the clipboard.
- Both labels come from the resource files, so the Persian and English builds
  show the same action.
- This is the first frontend increment after the logic layer closed: the remaining
  logic gaps (Diffie-Hellman ratchet, escrow, ownership transfer, expiry
  policy) are open protocol decisions rather than missing code.

### Verification

- Pending: this run compiles the row and its resource.

### Limitations and next exact action

- The list still scrolls as one column, so it does not jump to the newest
  message.
- Next exact action: move the setup screen's text into the resources, the last
  screen without an English version.



## 2026-12-10 — A Telegram-style front end

### Work completed

- The design system now carries a Telegram-like palette (blue accents, white
  incoming and green outgoing bubbles, a light and a dark scheme), a Vazirmatn
  typeface for every text style, rounded bubble and composer shapes, and the
  chat-only colors the Material scheme does not have.
- The chat is rebuilt around the conversation: a header with the family name,
  the peer's online state, a back action, and a menu; a reversed message list
  with day chips and bubbles that carry the time, a queued mark, a single sent
  check, and a delivered double check; a composer with a rounded field and a
  send button; and a tappable queued row that retries.
- Every technical action moved behind the header menu into a settings screen of
  cards: the radio, the family, the peers and their removal, the agreement keys,
  leaving, and the privacy statements.
- The app shell has three Telegram-style bottom tabs — setup, chat, invitations
  — instead of floating buttons over the setup screen.
- The old monolithic screen was deleted; the chat screen keeps every handler it
  had and reads its text from resources.

### Verification

- Runs failed twice on my own mistakes: the composable still had its old name,
  then a missing string and an unsupported `Text` parameter. Both are fixed and
  the run is pending.
- No screens were reviewed on a device or emulator; this is compiled, not seen.

### Limitations and next exact action

- There is no conversation list yet: the chat opens from the settings menu's
  peer list, which is not the Telegram flow.
- The setup and invitation screens still use their own layout.
- Next exact action: read the run, then build the peer list as the home screen.



## 2026-12-10 — The chat list as the home

### Work completed

- `MessagingRepository.observeChats` and a Room query return one row per
  conversation with its latest body, time, direction, delivery state, and
  queued count; the four test fakes implement it with an empty flow.
- `FamilyMeshChatsScreen` lists every authenticated device of the chosen family,
  newest first, with an avatar, the family name, the peer's short key, the last
  message (prefixed with "شما:" when it is outgoing), its delivery mark, and a
  queued badge. A family chip row appears when more than one family exists, and
  the "+" button opens the invitations screen.
- The app shell opens on the chat list, has three tabs (chats, invitations,
  setup), hides the tabs while a chat is open, and passes the chosen family and
  peer into `FamilyMeshChatScreen`, whose back action returns to the list.

### Verification

- The first run was cancelled by the next push; the corrected run is pending.
- The list and the rows are compiled, not seen.

### Limitations and next exact action

- There are no person names or profile photos: a row is a family and a device
  key, because the identity model has no person record.
- Next exact action: read the run, then give the setup and invitation screens
  the same shell.



## 2026-12-10 — One app bar and a localized setup screen

### Work completed

- `ui/components/MeshTopBar.kt` is the bar every screen now shares: a title, an
  optional back action on the leading edge, and an optional settings control on
  the trailing edge, each carrying a TalkBack description. The chat list lost its
  own copy of that bar, and the invitations screen replaced its headline and back
  button with the shared bar inside a `Scaffold`.
- `FamilyMeshHomeScreen` is wrapped in the same `Scaffold` with the shared bar,
  and every Persian literal on it moved to `values/strings.xml` and
  `values-en/strings.xml` under `setup_*` keys, so no screen holds text inline
  any more. Handlers that run in a coroutine read the resolved text through
  `context.getString`; layout text reads it through `stringResource`.
- Three statements on the setup screen were out of date and now match the
  implemented transports and crypto: the network row names one radio at a time
  and both ADRs, the encryption row says content is encrypted pairwise with a
  peer key that is compared and stored by hand, and the footer no longer calls
  itself a preview.

### Verification

- No local run: `testDebugUnitTest` and `assembleDebug` are the CI job on this
  push.
- Nothing was seen on a device or emulator; the bar and the moved strings are
  compiled, not reviewed.

### Limitations and next exact action

- The glyphs (‹ ⚙ ✉ ✚) are still text characters; no icon dependency was added.
- The setup screen still shows its steps as cards, not as Telegram's settings
  list rows, and the English layouts have never been looked at.
- Next exact action: read the run, then review the English (left-to-right)
  layout of all four screens.



## 2026-12-10 — Searching the chat list

### Work completed

- The chat list has a rounded search field under the app bar; it filters the
  rows of the chosen family by the peer's device key or the last message text and
  says so when nothing matches, so the list no longer only scrolls.

### Verification

- The previous commit on this branch passed the `verify` job; this one is the run
  in flight. Neither was seen on a device.

### Limitations and next exact action

- The search covers one family at a time and has no message history behind it:
  it filters the rows already loaded.
- Next exact action: read the run, then redraw the setup steps as list rows.



## 2026-12-10 — Setup as a settings list

### Work completed

- `ui/setup/SetupSettingsScreen.kt` replaces the single long setup page: two
  grouped sections (family, this device) with a row per task, and the shared
  composables `SetupScreen`, `SetupSection`, `SetupNavigationRow`,
  `SetupRowContent`, `SetupInfoRow` and `SetupColumn` that give every setup
  screen one bar and a settings-list body.
- Six screens now hold what the old page stacked as cards:
  `SetupFamiliesScreen` (families, the initial owner, the authenticated devices,
  creating a family), `SetupEnrollmentScreen` (the signed request both ways, the
  pending requests, the invitation claim), `SetupOwnerScreen` (owner decisions
  and the owner trust pin), `SetupFinalizeScreen` (the acceptance and the
  finalization), `SetupDeviceScreen` (display name and signing identity), and
  `SetupPrivacyScreen` (the privacy statements).
- Every handler moved with its logic unchanged; each screen injects only the
  services it uses, and `FamilyMeshHomeScreen.kt` is deleted. The app shell
  opens `SetupSettingsScreen` on the setup tab.
- The setup root uses a `when` over a nullable route, so a screen is a state
  value rather than a navigation dependency.

### Verification

- No local run: the `verify` job builds this commit. Nothing was seen on a
  device; the six screens are compiled, not reviewed.

### Limitations and next exact action

- A row opens a screen, but the root list has no per-row state summary yet (it
  does not say whether an identity exists or an owner is pinned).
- Next exact action: read the run, then show the state on the root rows.



## 2026-12-10 — The zemzeme flow, and a time on every row

### Work completed

- The user supplied the reference: `whisperbit-labs/zemzeme-android` (MIT, a
  bitchat fork). Its README was read and its flow — nickname first, the local
  mesh as the home list, one `+` to start a chat, verification before trust,
  read receipts — is now written down in `docs/ux.md` as a table that maps each
  part onto what this app has, has rejected (geohash channels), or still lacks.
- `SetupOwnerScreen` imported `InitialOwnerTrustBundle` from the wrong module;
  the type lives in `core:identity`, so the run failed and the import is fixed.
- Each conversation row now carries the time of its last message: a clock time
  for today, the word for yesterday, a short date before that, and nothing when
  the row has never exchanged a message. It uses the strings the chat screen
  already has, so no new resource was added.
- The chat header now shows the peer's device key under its online state, so a
  conversation names the device it belongs to.

### Verification

- The run for the setup split failed on that import before these changes; the
  fixed import, the row stamp, and the header key are in the run for this push.
- Nothing was seen on a device or emulator.

### Limitations and next exact action

- The rows still repeat the family name, because no peer name exists in the
  request or in the authenticated-device record.
- Next exact action: read the run, then carry a display name through the
  enrollment request, the approval, the acceptance, and a Room v14 column.



## 2026-12-10 — Deciding the peer name

### Work completed

- ADR 0032 decides the last gap in the zemzeme flow: an applicant's display
  name is a field of the signed enrollment request (`FMER1.` version 2),
  self-declared and authenticated only as "this key sent this name". The pending
  request stores it, finalization copies it from that pending record into the
  authenticated device (Room v14), and the conversation row and chat header show
  it above the device key, falling back to the family name for records older
  than v14.
- The ADR also states what the name is not: no person record, no address book,
  no rename flow, nothing shared by the inviter, and no profile photo or status.
- `docs/ux.md` and the roadmap point at the decision instead of at an open
  question.

### Verification

- Documentation only, so the run for this push is the existing `verify` job over
  unchanged source.
- Nothing was seen on a device.

### Limitations and next exact action

- The name now travels and is signed: `DeviceEnrollmentRequest` and
  `SignedDeviceEnrollmentRequest` carry it, the signing payload is version 2
  (domain `FamilyMesh:device-enrollment-request:v2`), `FMER1.` is version 2, and
  a zero-length name is written as such. The applicant's local display name is
  what the setup screen sends.
- It is still dropped after acceptance: the pending request holds it in the
  domain model, but the Room mapping and the table have no column yet, and
  finalization does not copy it, so no screen can show a peer name.
- Next exact action: add `display_name` to the pending and authenticated tables
  (Room v14 and its migration), read it back in the nonce store, copy it at
  finalization, and show it on the conversation row and the chat header.



## 2026-12-10 — The peer name in the store and on the screen

### Work completed

- Room v14 adds a `displayName` column to `pending_enrollment_requests` and to
  `authenticated_family_devices` (`MIGRATION_13_14`, `NOT NULL DEFAULT ''`, so a
  row written before v14 keeps an empty name rather than failing the migration).
  The entities declare the same default, so Room's schema check matches the
  migrated table.
- The name is written by the nonce store and read back by it, copied from the
  pending request at finalization (never from the acceptance), and carried into
  the authenticated device record, so the owner keeps the exact name it approved.
- The chat list row and the chat header now show that name, falling back to the
  family name for a device whose record has none; the short device key stays
  under the title, because the name is unverified text. The owner inbox row and
  the pending list on the enrollment screen show the name too.

### Verification

- The `verify` job for this push is the build and test check; the previous
  commit's run passed. The migration test walks every start version to the
  current one, so v14 is covered by the existing loop.
- Nothing was seen on a device; the rows and the migration are compiled, not
  observed.

### Limitations and next exact action

- The name is what the applicant chose: it proves no person, is not unique, and
  cannot be renamed without a signed artifact (ADR 0032).
- A device enrolled before v14 shows the family name until it is enrolled again.
- Next exact action: read the run, then take the next item of `docs/ux.md` — the
  verification sheet from the chat header.



## 2026-12-10 — Fixing the migration fixtures, and a search by name

### Work completed

- The run for Room v14 failed in `FamilyMeshMigrationTest`: two fixtures wrote
  with `INSERT INTO ... VALUES (?, ...)` against a table that now has one more
  column, so SQLite refused the row. Both inserts now name the columns they
  fill, and the name takes the migration's own default — before v14 the column
  does not exist, after it the column is present and the insert still works.
- The chat-list search also matches the peer's display name, so a named
  conversation is found by typing its name rather than only its key.

### Verification

- The fixtures were the only failure the run reported; the `verify` job for this
  push is the check. Nothing was seen on a device.

### Limitations and next exact action

- A device enrolled before v14 has no stored name and is found by its key only.
- Next exact action: read the run, then open the verification sheet from the
  chat header instead of a settings screen.



## 2026-12-10 — The verification sheet

### Work completed

- Tapping the peer's name in the chat header opens a modal bottom sheet
  (zemzeme's verification sheet): the peer's name, its short device key, the
  statement that neither is verified, this device's agreement-key text when it
  has one, and a button that opens the settings where the peer key is pasted,
  checked, and stored.
- The header row keeps its back and menu actions; only the name area is
  clickable, and a chat with no selected peer does not open the sheet.

### Verification

- The `verify` job for this push is the check; the previous run passed.
- Nothing was seen on a device; the sheet is compiled, not opened.

### Limitations and next exact action

- The sheet does not paste, check, or pin a peer key itself; it routes to the
  settings card that does.
- Next exact action: the last item of `docs/ux.md`, an app lock with a PIN and
  biometrics.



## 2026-12-10 — The PIN app lock

### Work completed

- ADR 0033 decides the last item of the zemzeme flow that needed a decision:
  the lock is a device-local 6–12 digit PIN stretched with
  PBKDF2-HMAC-SHA256 (120 000 iterations, 16-byte salt, 32-byte hash), of
  which only the salt, the count, and the hash are stored; the PIN never is. It
  gates the screens and encrypts nothing by itself, there is no recovery, and
  biometric unlock is open because it would need a new dependency.
- `AppLockPinPolicy` holds the rules, the derivation, and a constant-time
  comparison; `AppLockPinPolicyTest` covers a correct PIN, a wrong one, a short
  or non-numeric one, two salts, a changed iteration count, a bad salt length,
  and reproducibility.
- `PreferencesAppLockRepository` writes the salt, hash, and iteration count to
  the existing small settings store, so there is no Room change and no
  migration. It is registered in the app module.
- `AppLockScreen` is the gate; `FamilyMeshApp` shows it and stops before the
  tabs while the lock is on, and unlocks until the process ends. The setup list
  gained an `App lock` row that turns the lock on with two typed PINs or off
  again, and says that a forgotten PIN cannot be recovered.

### Verification

- No local run: the `verify` job for this push compiles the modules and runs
  the new JVM test. Nothing was seen on a device.

### Limitations and next exact action

- The gate is per process, not per foreground return; and the PIN protects the
  screens, not the database file, which stays inside the app sandbox.
- Next exact action: read the run, then decide the foreground re-lock and the
  biometric dependency with the owner.



## 2026-12-10 — The Robolectric fetch, not the code

### Work completed

- The run after the app lock failed with all 36 Room tests reporting
  `java.io.IOException at HttpURLConnection` under
  `MavenArtifactFetcher`: Robolectric fetches its Android runtime jar from
  Maven Central at test time, and that fetch failed on the runner. The app
  module compiled in the same run, so the lock's own code was not the cause.
  The missing `lock_remove` label found earlier is fixed and compiled.
- CI now caches `~/.m2/repository/org/robolectric` across runs and retries the
  unit-test task up to three times, only when the log shows that fetch failing;
  any other failure still stops the run on the first attempt.

### Verification

- The `verify` job for this push is the check; the previous run proved the app
  and the new test compile and that only the runtime fetch failed.

### Limitations and next exact action

- The first run after the cache key changes still has to download the jar once,
  and the key follows the Robolectric version in the version catalog.
- Next exact action: read the run, then the foreground re-lock and the
  biometric dependency with the owner.



## 2026-12-10 — Font Awesome icons, a lighter dark theme, and a way back

### Work completed

- Font Awesome 6 Free Solid is shipped as a font
  (`core/designsystem/src/main/res/font/fa_solid_900.ttf`, CC BY 4.0) instead of
  adding an icon dependency. `FontAwesomeSolid` is the family and `MeshIcons`
  names the code points: back, chevron, close, settings, menu, search, plus,
  send, chats, invitations, check, checks, clock, fail, lock, user, users,
  shield, key, copy, info, radio.
- Every drawn icon now comes from that font: the app bar's back and settings,
  the bottom tabs, the chat list's plus, search, empty state and delivery marks,
  the chat's back, menu, send and delivery marks, the settings rows' chevron and
  the choice rows' check.
- The dark scheme is now Telegram's blue-grey rather than a near-black one:
  background `#1A2533`, bar and list `#22303E`, incoming bubble `#26343F`,
  outgoing `#2B5278`, with the composer, date chip and wallpaper moved with it.
- The setup list has a back action to the chat list, so the gear on the chat
  list is not a one-way door any more.

### Verification

- The `verify` job for this push is the check; nothing was seen on a device, so
  the new palette and the icon font are compiled, not reviewed.

### Limitations and next exact action

- Font Awesome needs its attribution (CC BY 4.0); the README's Fonts section
  states it, and a licence file is the next thing to add next to the font.
- Still missing from the app: a real radio run between two devices, the
  Diffie-Hellman ratchet, cross-device membership sync, media and voice notes,
  message notifications and a foreground service, biometric unlock, and release
  signing. None of these is a one-file change, so they follow one at a time.
- Next exact action: read the run, then add the Font Awesome licence file and
  the message notification path.



## 2026-12-10 — Keeping the mesh alive, and the first notification

### Work completed

- `MeshService` is a connected-device foreground service: the app starts it
  once, it holds the process while the mesh is in use, and it starts no radio
  of its own — the radio still belongs to the chat screen. Its persistent
  notification says exactly that, so the app does not claim a background radio.
- `MeshNotifications` creates two channels (mesh status, messages), builds the
  status notification, and posts a message notification that opens the app. The
  small icon is a vector drawable, so no icon dependency was added.
- The manifest gains `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`,
  `FOREGROUND_SERVICE_CONNECTED_DEVICE` and the service declaration; the app
  asks for the notification permission once and starts the service while it is in
  the foreground.
- A message that a peer other than the open chat stores is notified, so a
  message from another family device is not silent while one conversation is
  open. The notification never repeats the message on the screen.

### Verification

- The `verify` job for this push is the check. Nothing was seen on a device,
  so the service, the channels and the notification are compiled, not observed.

### Limitations and next exact action

- A message still only arrives while a chat screen owns the radio, because the
  receive loop lives there; the service holds the process, not the loop.
- The next step is to move the receive loop into the service, so a message
  arrives with no chat open, and then to add media and voice notes.



## 2026-12-10 — Receiving with no chat open

### Work completed

- `MeshService` now starts Bluetooth LE itself once `BLUETOOTH_SCAN` and
  `BLUETOOTH_CONNECT` are granted, receives every inbound frame through
  `MessageReceiveService`, sends the sealed receipt for a stored message, and
  posts its notification. A message therefore arrives while no chat screen is
  open, which was the gap left by the previous step.
- `MeshRuntime.activeTransport()` exposes the transport already running, and both
  chat-screen radio launchers fall back to it: a chat that opens after the
  service started the radio keeps sending and receiving instead of failing on
  "another radio is already running".
- A frame that reaches both the service loop and an open chat loop is refused by
  the message pipeline's replay check, so nothing is stored twice; the receipt is
  sent by whichever loop stored the message first.

### Verification

- The `verify` job for this push is the check. Nothing was seen on a device:
  the service loop, the permission gate, and the fallback are compiled and
  unit-tested only where they touch the pipeline.

### Limitations and next exact action

- The service starts one radio (Bluetooth LE) and never switches; choosing
  Wi-Fi Direct still needs a fresh process, and the service does not re-lock or
  restart a radio that the system stops.
- The next step is media and voice notes over the same link frame, or the
  Diffie-Hellman ratchet, in that order.



## 2026-12-13 — The rotation slot that a second rotation deleted

### Work completed

- Review of the two-phase rotation found a defect that one rotation (after a
  removal) never reaches: the Keystore kept the prepared key in a single fixed
  slot, and `commitAgreementKey` switched to it and then deleted the *previous
  active alias* — which, after the first rotation, is that same slot. A second
  rotation in a row, exactly what post-compromise recovery asks the user to run
  on both devices, deleted the freshly committed key and broke every pair of the
  family.
- `AgreementKeySlots` now names two stable slots and the inactive one, keeps
  the existing installation's aliases (`…v1` and `…pending`) so a device that
  already rotated still works, and refuses an unknown persisted alias.
  `prepareAgreementKey` and `discardPreparedAgreementKey` only touch the
  inactive slot; `commitAgreementKey` validates that the prepared key is that
  slot, writes the active alias and key id first and deletes the previous key
  afterwards, and restores the previous selection in memory when the disk write
  fails instead of losing the prepared key.
- Every Keystore operation of the manager is serialized with a mutex on
  `Dispatchers.IO`, so a removal rotation and the recovery button cannot
  interleave two preparations.
- `AgreementKeySlotsTest` pins the slot arithmetic: four rotations in a row
  never prepare into the active slot, a legacy installation whose active alias
  is `…pending` still prepares into `…v1`, and an unknown persisted alias is
  refused.

### Verification

- The `verify` job for this push builds and tests it; the previous commit
  (`0642e0b`, recovery UI and service) passed. Nothing was run on a device,
  and this defect would only have been observed on two phones running a real
  recovery after a clean removal.

### Limitations and next exact action

- The Keystore code itself (prepare, commit, delete) still has no Android
  instrumentation test; the slot arithmetic is what is unit tested.
- Next exact action: after the run, the two-device checklist gains a second
  rotation step and the remaining gaps are the protocol ones (COSE wire
  representation, full double ratchet) and release work.



## 2026-12-13 — Neomorphism and a shorter way into the setup list

### Work completed

- **Review of the logic**: the last run (`cc3ab93`) passed, so the logic
  layer of everything accepted in this session is green: unit tests, the debug
  APK, and the Room schema snapshot. The review of the rotation manager it
  carried is recorded in the entry above; no further defect was found in the
  layer that reads the wire, stores a message, fans out a group, or rotates a
  key.
- `Neumorphism.kt` in the design system adds `Modifier.neuRaised` and the two
  wrappers `NeuSurface` and `NeuIconSurface`: a surface keeps the page colour
  and takes its depth from a light shadow on one side and a dark shadow on the
  other, with a shallower variant for a pressed state, and a lighter light
  shadow in the dark scheme. It is drawing only — labels, TalkBack descriptions,
  and touch targets are unchanged.
- Applied to what the user touches first: the chat bubbles, the chat list's
  action button, and the panels of the setup list. A bigger sweep (rows,
  composer, sheets) is the next step, not claimed as done.
- The setup list now opens with **Start here** — help, families, enrollment,
  and the app lock — and keeps the manual ceremony (owner decisions,
  finalization, this device's profile and identity, privacy) under **Advanced**,
  so a new user is not shown eight equally weighted technical rows.

### Verification

- The `verify` job for this push compiles and tests it; the previous commit
  (`cc3ab93`) passed. Nothing was seen on a device, so the shadow tint and the
  grouping are compiled, not reviewed.

### Limitations and next exact action

- Neomorphism currently covers three places, not every surface; the composer,
  the settings rows, and the lock screen are still Material surfaces.
- The English (left-to-right) layout and the accessibility of the new shadow
  contrast have not been reviewed on a device.
- Next exact action: read the run, then finish the neomorphic sweep (composer,
  the settings rows, the lock screen) before the two-device checklist is run.



## 2026-12-13 — The neomorphic sweep, and the logic review closing

### Work completed

- The logic review closed green: `63732cb` passed, so every accepted decision of
  this session — enrollment, invitations, removal, group, attachments, voice,
  rotation, recovery, the service, and the Keystore slot correction — is behind
  a green unit-test run and a debug build.
- The neomorphic sweep reached the places the user touches most after the first
  cut: a conversation row is now a raised card, and the attach and send controls
  of the composer are raised circles, with the send control dimming to the
  surface colour while the message is empty. `NeuIconSurface` gained a
  content-alignment parameter so a glyph stays centred.
- The app bar and the rows inside the setup panel are still flat; that is
  deliberate for now, so a title bar and a long list do not read as a stack of
  floating cards.

### Verification

- The `verify` job for this push compiles and tests the sweep; the previous
  commit (`63732cb`) passed. Nothing was seen on a device, so the row shadow,
  the button depth, and the dimmed send state are compiled, not reviewed.

### Limitations and next exact action

- Neomorphism still misses the app bar, the lock screen, and the invitation
  screen; the shadow contrast has not been reviewed with TalkBack or in the
  English (LTR) layout.
- Next exact action: read the run, then extend the style to the lock screen and
  the invitation screen and review the contrast on a device.



## 2026-12-13 — Saying what a conversation needs first

### Work completed

- The peer settings screen now starts with one sentence a user can act on:
  choose a family and tap a peer device, and the other cards show status and
  security and are not needed for an everyday conversation. The nine cards are
  unchanged; the screen no longer opens with no explanation of which two of them
  start a conversation.
- The previous run (`96772a4`, the neomorphic sweep) passed, so every change of
  this session is behind a green unit-test run and a debug build.

### Verification

- The `verify` job for this push compiles and tests it. Nothing was seen on a
  device, so the new sentence and the card order are compiled, not reviewed.

### Limitations and next exact action

- The technical cards are still in the same list as the two everyday ones; folding
  them under an advanced section is the next step, and the neomorphism still
  misses the app bar, the lock screen, and the invitation screen.
- Next exact action: read the run, then fold the devices, key, rotation, and
  privacy cards under an advanced section and extend the style to the lock screen.



## 2026-12-13 — Peer settings fits on one screen again

### Work completed

- The peer settings screen now opens with the two controls a conversation
  needs — the family, the peer device, and the radio that reaches it — and the
  two agreement-key cards and the recovery rotation are folded under an
  **Advanced** toggle. That is four technical cards a user no longer scrolls
  past before sending a message.
- The hint added in the previous entry stays at the top, so the screen says what
  to do before anything else; the toggle says *Advanced: keys and rotation* and
  *Hide advanced* in both languages.

### Verification

- The previous run (`b60f43d`, the hint and the neomorphic sweep) passed.
  The `verify` job for this push compiles and tests the fold; nothing was seen
  on a device, so the collapsed state and the toggle are compiled, not opened.

### Limitations and next exact action

- The radio and peer-selection cards still share the screen with the leave and
  privacy cards; folding those too is the next cut.
- Neomorphism still misses the app bar, the lock screen, and the invitation
  screen.
- Next exact action: read the run, then extend the neomorphic style to the lock
  screen and review the shadow contrast there.



## 2026-12-13 — The fingerprint button that refused to ask again

### Work completed

- The lock screen asked for the fingerprint once per gate and never again:
  cancelling the system prompt left the user with a button labelled with the
  fingerprint title that only set "the fingerprint failed", so the only way back
  was the PIN even though the sensor was working.
- The prompt is now one local function, called once when the gate appears and
  again by that button, so a cancelled or failed prompt can be retried without
  closing the app. A failure that arrives twice still says so, and the PIN stays
  the fallback.
- The previous run (`5cb9033`, the advanced fold in the peer settings) passed.

### Verification

- The `verify` job for this push compiles and tests it; nothing was seen on a
  device, so the re-prompt was never shown on a sensor here.

### Limitations and next exact action

- The system prompt is the only biometric path; a device without an enrolled
  fingerprint falls back to the PIN silently.
- Neomorphism still misses the app bar, the lock screen, and the invitation
  screen.
- Next exact action: read the run, then draw the lock screen's action in
  neomorphism and fold the leave and privacy cards of the peer settings.



## 2026-12-13 — The lock gate in neomorphism

### Work completed

- The lock screen's unlock control is a raised neomorphic surface now: it
  keeps the primary colour once six digits are typed, dims to the surface
  colour before that, and keeps its whole width as one touch target. The
  fingerprint control below it stays an outlined button, so the two actions are
  still told apart by shape as well as by label.
- The previous run (`2dd1294`, the fingerprint retry) passed.

### Verification

- The `verify` job for this push compiles and tests it; nothing was seen on a
  device, so the raised lock control and its dimmed state are compiled, not
  reviewed.

### Limitations and next exact action

- Neomorphism now covers the chat list, a chat, the peer settings panels, and
  the lock gate; the app bar and the invitation screen stay flat.
- The shadow contrast has not been reviewed with TalkBack or in the English
  (left-to-right) layout on a device.
- Next exact action: read the run, then draw the invitation screen's create
  action in the same style and write the accessibility review notes.



## 2026-12-13 — The accessibility review, and three targets below the minimum

### Work completed

- `docs/accessibility.md` records the review: the touch targets, the labels and
  state a screen reader receives, the contrast of the dark scheme, the direction
  handling, and the five things a device session must check.
- Three controls were below Material's 48 dp and are now 48 dp: the app bar's
  back and settings controls (44 → 48, `ui/components/MeshTopBar.kt`), the chat
  header's back and menu controls (40 → 48), and the composer's attach (40 → 48)
  and send (46 → 48) controls.
- The previous run (`2abd73f`, the lock gate in neomorphism) passed.

### Verification

- The `verify` job for this push compiles and tests the new sizes; nothing was
  run with TalkBack, so what a screen reader reads is documented, not heard.

### Limitations and next exact action

- The invitation screen's revoke and copy buttons and the choice rows in the peer
  settings are still under 48 dp; a delivery mark is still read as a glyph rather
  than as "sent" or "delivered".
- The neomorphic shadow contrast and the English (left-to-right) layout have not
  been looked at on a device.
- Next exact action: read the run, then raise the invitation buttons and give the
  delivery marks a state description.



## 2026-12-13 — The delivery state compiled, the last small targets, and a raised app bar

### Work completed

- The delivery mark's state description compiled the wrong way in the chat list:
  `stringResource` sat inside `Modifier.semantics {}`, whose lambda is not a
  composable function, so `d6294a0` failed `verify` with
  `@Composable invocations can only happen from the context of a @Composable
  function` at `FamilyMeshChatsScreen.kt:439`. The label is read in the row's
  body now and the semantics block only assigns it — what the chat screen
  already did.
- The invitation screen's buttons were the last controls under Material's 48 dp:
  create, copy the invitation, inspect, confirm and store, create the claim,
  delete, copy the claim, and revoke, plus the family, role, and lifetime
  choices. Each is a 48 dp row now, and the screen's actions span its width
  (`ui/invitations/FamilyMeshInvitationsScreen.kt`).
- A peer settings choice row (a family, a device) was a text row inside a card;
  it is a 48 dp `selectable` row with `Role.RadioButton`
  (`ui/messaging/FamilyMeshChatScreen.kt`), so it is announced as a radio
  button with its chosen state.
- The app bar is a raised panel now, `neuRaised` with the system's large shape,
  so every screen's header takes the depth the rows below it have
  (`ui/components/MeshTopBar.kt`).
- `docs/accessibility.md` and the README record what changed, and what is now
  unchecked rather than unmet.

### Verification

- The `verify` job for this push compiles the app, runs the unit tests, and
  writes the Room schema artifact; the previous run (`74aae0d`) passed. Nothing
  was seen on a device: the raised app bar and the wider choice rows are
  compiled, not looked at, and TalkBack was not run.

### Limitations and next exact action

- Neomorphism now covers the chat list, a chat, the peer settings panels, the
  lock gate, and the app bar; the invitation screen keeps plain Material
  buttons on purpose, since it is a list of codes to copy.
- The setup screens' and peer settings' Material buttons keep Material 3's own
  height; that Material draws them in a 48 dp interactive size is trusted, not
  measured.
- The shadow contrast, the English (left-to-right) layout, and every TalkBack
  claim still need the device session in `docs/accessibility.md`, and the
  two-phone checklist in `docs/verification.md` still needs two Android 12+
  phones and the debug APK.
- Next exact action: run the two-phone checklist, which is the only phase no
  automated run can reach.



## 2026-12-13 — The invitation-bound decision, designed, and two stale documents corrected

### Work completed

- `docs/architecture/decisions/0037-invitation-bound-decision.md` closes the
  last gap ADR 0026 and ADR 0029 left open — an owner decision that says
  nothing about the invitation the request came from. It designs four things and
  nothing else: the verified claim is recorded on the pending request
  (Room v16, first binding wins, a second invitation refused); the decision
  carries the invitation, with an empty field signing the unchanged
  `FamilyMesh:enrollment-decision:v1` payload so every stored `FMOD1.` text and
  every existing acceptance keeps verifying, and a bound decision signing a
  distinct `v2` payload in a distinct domain so an invitation can never be
  stripped off; the ledger stores the field and treats a second artifact that
  names another invitation as a conflict; and finalization gains a typed
  `InvitationBindingMismatch`. `FMRC1.`, `FMER1.`, `FMJA1.`, and the
  enrollment request payload stay as they are.
- The ADR also says what it does not do: no atomic invitation redemption,
  because the invitation belongs to the inviter's installation, and no
  cross-device propagation.
- `docs/roadmap.md`: the finalization-ledger and derived-inbox line was already
  implemented (ADR 0029 follow-ups) and is ticked; the invitation-reference
  line now points at ADR 0037 and stays open until it is implemented.
- `docs/ux.md` said the display name, the verification sheet, the app lock,
  biometrics, and voice and media were still missing, all of which shipped in
  ADR 0032/0033/0034. The section now lists them as implemented and names the
  real gaps instead: no read state, no in-chat search, no reply, forward, or
  delete, no per-chat pin or mute, no group management from the group view, and
  no two-device run.

### Verification

- Documentation only: the previous code run (`4f1d197`'s tree and `a1c489a`
  before it) is green, and this push changes no source file. Nothing here has
  been implemented, so nothing here is claimed as working.

### Limitations and next exact action

- ADR 0037 is proposed, not accepted, and none of its five decisions is in the
  code yet.
- Next exact action: implement ADR 0037 in the order it lists — the identity
  payload and codec, then the two Room v16 columns with their migration and DAO
  cases, then the claim acceptance, then the finalization outcome — with
  `EnrollmentDecisionTest`, `OwnerDecisionDaoTest`, `FamilyMeshMigrationTest`,
  and `InvitationClaimAcceptanceServiceTest` extended before the push.



## 2026-12-13 — The owner decision now names the invitation

### Work completed

- ADR 0037 is implemented. `SignedEnrollmentDecision` carries an
  `invitationId`; a decision without one signs the unchanged
  `FamilyMesh:enrollment-decision:v1` payload and writes the version-1
  `FMOD1.` envelope byte for byte, while a decision that names an invitation
  signs `FamilyMesh:enrollment-decision:v2` with the invitation field and
  writes a version-2 envelope. Both versions decode, so every stored artifact
  keeps verifying, and the invitation cannot be stripped off a decision.
- Room v16 (`MIGRATION_15_16`) adds `pending_enrollment_requests.invitationId`
  and `owner_issued_decisions.invitationId`, both `TEXT NOT NULL DEFAULT ''`,
  so a row written before them reads as "no invitation" instead of an invented
  one. `EnrollmentNonceDao.bindPendingRequestInvitation` binds only a pending,
  unbound request, so the first claim wins and a second invitation is refused;
  `OwnerDecisionDao` compares the invitation when it decides whether a second
  artifact conflicts with the first.
- `InvitationClaimAcceptanceService` records the invitation the claim verified
  after the inviter's authority check, and reports the new typed
  `ClaimNotRecorded` when the request is gone or already bound to another
  invitation. The enrollment screen prints it as a sentence.
- `EnrollmentFinalizationService` gains
  `InvitationBindingMismatch`, checked after the ledger comparison: the
  decision must answer exactly the invitation the request records, both ways.
- The owner decision signer takes the invitation from the request it already
  receives, so no caller passes one; `OwnerDecisionIssuanceService` records it
  in the ledger with the artifact.
- Found while wiring it: `RoomEnrollmentFinalizationRepository` built the
  pending request without its `displayName`, so an enrollment finalized on the
  owner device stored an empty name even though the request carried one. It is
  mapped now, and `RoomEnrollmentDecisionRepository` maps the name and the
  invitation the same way.
- The owner inbox row prints the invitation the request was verified against,
  and its state as a sentence: it used to print the enum name
  (`PENDING_REVIEW`, `APPROVED_WAITING_ACCEPTANCE`, `REJECTED`, `UNAVAILABLE`),
  which is the raw-label defect class the setup sweep closed elsewhere. Four
  new strings carry the states, one carries the invitation, and the Persian
  strings are the default.
- Tests: `EnrollmentDecisionTest` covers a version-1 envelope that stays
  version 1, a version-2 round trip that still verifies, and a replaced
  invitation that invalidates the signature; `EnrollmentFinalizationServiceTest`
  covers a decision for another invitation (refused) and a decision that answers
  the recorded one (finalized).

### Verification

- The `verify` job for this push compiles every module, runs the unit tests
  including the Room migration test from versions 1..13 up to v16, and writes
  the debug APK. The screens were not opened: what the enrollment and owner
  screens print is compiled, not read on a phone.

### Limitations and next exact action

- `FamilyMeshMigrationTest` still starts from versions 1..13, so a v15 file
  that already holds a pending request and a ledger row is not a start version.
- The invitation is not marked redeemed by this change: it belongs to the
  inviter's installation, and that is cross-device work.
- Next exact action: add the v15 start version to the migration test, then run
  the two-device checklist in `docs/verification.md`.



## 2026-12-13 — The migration test starts where the columns already exist

### Work completed

- `FamilyMeshMigrationTest` started every case at versions 1..13, so a
  database that predates the two newest name columns and the attachment
  columns was never opened directly: only the chain 13 → 16 was. It now
  starts at `1..15`, and its historical fixture builds the v14 and v15 shapes
  itself — `displayName` on the pending request and on the authenticated
  device, and `attachmentKind`, `fileName`, and `attachmentByteCount` on a
  message.
- The v14 seed rows carry a name now, and the test asserts both names survive
  the migration into v16. It also asserts that a row written before v16
  arrives with an empty `invitationId` rather than an invented one, which is
  what `MIGRATION_15_16` promises (ADR 0037).
- The previous run (`be46d0e`, the invitation-bound decision) passed, so the
  code this test covers is behind a green unit-test run and a debug build.

### Verification

- The `verify` job for this push runs the extended migration test from every
  start version 1..15 up to v16 and closes with Room's schema validation;
  nothing was run on a device.

### Limitations and next exact action

- The test still builds its historical schema from the statements the
  migration chain assumes, not from an exported historical snapshot; the
  schema snapshots remain the reference for that (ADR 0014).
- Next exact action: run the two-device checklist in `docs/verification.md`,
  which is the only phase no automated run reaches.



## 2026-12-13 — A refused invitation is a sentence, not a type name

### Work completed

- The invitation screen printed `inspected.toString()` for a refused invitation
  and passed `result.result.toString()` into the refusal line of the onboarding
  step, so a user saw `Expired` or `Accepted(invitation=…)` instead of a
  sentence. `inspectionLabel` now maps each refusal to its own string —
  expired, revoked, already redeemed, another family, a bad text, a failed
  signature — and both places use it. Seven strings, Persian default and
  English.
- The README paragraph that the last change rewrapped badly reads as one
  sentence chain again.

### Verification

- The `verify` job for this push compiles the screen and the resource table and
  runs the unit tests. The labels themselves were not read on a phone.

### Limitations and next exact action

- `R.string.inspection_result` is now unused; it stays because removing it is
  churn, not a fix.
- Next exact action: run the two-device checklist in `docs/verification.md`,
  which is the only phase no automated run reaches.



## 2026-12-13 — Search inside one chat, and the roadmap stops overstating its gaps

### Work completed

- A chat is searchable now. The magnifier in the chat header opens a field
  under the header; the message list keeps the messages whose text — or, for an
  attachment, whose file name — contains the query, ignoring case. A count sits
  beside the field, the newest match is in view because the list stays reversed,
  and the close glyph on the same row empties the query and hides the row.
  `messagesMatching` is the whole filter and it is a plain function; the search
  adds no schema, no persisted state, and no message action.
- `docs/roadmap.md` carried pairs of lines for the same work — the symmetric
  ratchet, its counter, and the service wiring each had an unchecked twin of
  the ticked line below it, the invitation lifecycle had a leftover
  "only after protocol review" guard, and the peer-discovery line claimed
  queueing and delivery acknowledgement were missing when both exist. Those are
  corrected; what is genuinely open is unchanged.
- `docs/ux.md` lists a chat search as shipped, and the roadmap carries the new
  line.

### Verification

- The `verify` job for this push compiles the screen, the resource table, and
  the unit tests. The search field was not opened on a phone: the filtering is
  compiled and its logic is one function, not exercised by a test.

### Limitations and next exact action

- The filter matches the body of a text message and the file name of an
  attachment; it does not search inside an attachment, and it does not
  highlight the matched text in a bubble.
- Next exact action: let a bubble delete its message locally, which needs one
  DAO delete, one repository method, and a long-press action, or run the
  two-device checklist, which is the only phase no automated run reaches.



## 2026-12-13 — A bubble can delete its message on this device

### Work completed

- Long-pressing a bubble asks whether to delete that message here. It is a
  local deletion and the dialog says so: the peer keeps its own copy, nothing
  is sent to it, and the message ID stays spent in the store, so a replayed
  envelope cannot restore the row. Deleting an attachment removes only the
  metadata row; the bytes lived in the body, which goes with the row.
- `MessageDeletionStore` is a narrow interface of its own rather than a fourth
  method on `MessagingRepository`: six in-memory fakes implement that
  repository, and a delete on it would have changed all six for a capability
  only the real store and one screen need. `RoomMessagingRepository`
  implements both, the DAO gained one `DELETE`, and the app binds the store
  from the same DAO.
- A bubble is now `combinedClickable`: a tap still copies a text message, and
  a long press always opens the delete question, including on an attachment.
- `docs/ux.md` and the roadmap carry the new capability.

### Verification

- The `verify` job for this push compiles the interface, the DAO query, the
  zero-argument Koin binding, and the long-press path, and runs the unit
  tests. Nothing was pressed on a phone: no test opens the dialog or deletes a
  row.

### Limitations and next exact action

- The deletion has no automated test; the DAO query is the same shape as the
  conversation delete, which is covered.
- Next exact action: reply and forward, which need a quoted message in the
  bubble and a new send path, or the two-device checklist in
  `docs/verification.md`, which is the only phase no automated run reaches.



## 2026-12-13 — The neomorphic sweep closes on every surface

### Work completed

- Three surfaces were still flat while the rest of the app was raised:
  a chat's own header (`ChatTopBar`) kept a Material `Surface` with
  `shadowElevation = 2.dp`, the tab bar kept a `Surface` with 10 dp, and the
  peer settings' cards were Material `Card`s. All three are `neuRaised` now,
  with the page colour around them, so a chat, the app shell, and the settings
  panels take the same depth as the rows beside them.
- The accent actions are raised too: a chat's empty-state settings action was a
  filled Material `Button` and is a raised primary slab with the same 48 dp
  target, and the message search panel is a raised row instead of a bare field
  on a flat strip.
- `README.md` now states the rule and the exceptions: the containers and the
  accent actions are raised, and text fields, dialogs, sheets, small inline
  buttons, and the invitation screen's copy buttons stay Material because an
  input, a modal, and a code to hand over need Material's own affordances.
  Six `docs/accessibility.md` claims are untouched: every changed control
  keeps its 48 dp target, its label, and its role.

### Verification

- The `verify` job for this push compiles every changed screen; the new depth
  and the two-tone shadows were not looked at on a phone, so what is claimed
  here is that the code path is the same `neuRaised` the rows already use,
  not that the result was seen.

### Limitations and next exact action

- The setup screens' and peer settings' Material buttons are still Material:
  converting them needs a shared raised-button component, which is the next
  visual cut rather than a per-call-site edit.
- Next exact action: add that component and use it for the primary action of
  each setup screen, then run the two-device checklist in
  `docs/verification.md`.



## 2026-12-13 — One raised button for every primary action

### Work completed

- `NeuButton` joined the design system: `neuRaised` with the click on top, a
  48 dp minimum, a dimmed surface when it is disabled, and a
  `LocalContentColor` that follows the accent colour — so a call site changes
  one word and keeps its `enabled`, its `modifier`, and its `Text` untouched.
- Every filled Material button in the app is a `NeuButton` now: create the
  device identity, create a family, establish the initial owner, create the
  enrollment request, accept and finalize, set and remove the PIN, enable
  Bluetooth, start a chat from the empty list, create an invitation, and
  store a confirmed invitation. The one lambda that returned early
  (`return@Button`) returns from `return@NeuButton`.
- What stays Material is a rule now, not an accident: text fields (an input
  needs the cursor, selection and error affordances), dialogs, menus and the
  attach sheet (a modal is drawn above the app), and outlined secondary
  actions inside a raised panel (copy a code, verify a peer key, leave a
  family), which must not compete with the primary action next to them.
- `README.md` states the button rule and the three exceptions.

### Verification

- The `verify` job for this push compiles every screen that changed and runs
  the unit tests; the raised slabs were not looked at on a phone, so what is
  claimed is that each primary action now uses the same component, not that it
  was seen.

### Limitations and next exact action

- Two labels are now on the accent colour rather than on the surface, so a
  person should look at the contrast of the disabled state on a device; the
  colours are the scheme's `onPrimary` and `onSurfaceVariant`.
- Next exact action: run the two-device checklist in `docs/verification.md`,
  which is the only phase no automated run reaches.
