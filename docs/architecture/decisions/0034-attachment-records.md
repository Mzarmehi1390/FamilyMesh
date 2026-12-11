# 0034. Attachment records inside the text envelope

Date: 2026-02-24

## Status

Accepted

## Context

Messages were text only: the body of a sealed `FMM1.` envelope was limited to
2,000 characters and the AEAD plaintext to 4,096 bytes. A family messenger
needs photos and files, but ADR 0015 keeps the message envelope a *text*
envelope and ADR 0016 keeps the body a single row in the local message store.
The transport framing layer already accepts transfers up to 128 KiB
(`MeshFrameCodec.MAX_PAYLOAD_BYTES`), far above what the envelope used.

## Decision

An attachment rides through the same body the text does, in a bounded
`FMAK1.` record:

    FMAK1.<unpadded-base64url(record)>

    record := kind(1 byte) | name-length(1 byte) | name(UTF-8) |
              content-length(4 bytes) | content(bytes)

* `kind` is `0` (image) or `1` (file); the name is at most 96 characters
  (192 UTF-8 bytes); the content is at most 48 KiB. The record is Base64URL,
  so no character of the body can break the text envelope or the store.
* The double encoding is accepted on purpose: it keeps ADR 0015's sealed
  text envelope, its codec, and the single message row untouched. The
  content is already end-to-end encrypted before it is encoded, so the
  encoding is not a second confidentiality layer, only a carrier.
* The bounds move with the record, not per message kind: the AEAD plaintext
  cap rises to 64 KiB (`AesGcmContentCipher`), the envelope payload cap to
  96 KiB and its text cap to 120,000 characters (`SealedMessageTextCodec`),
  and the stored body cap to 120,000 characters (`ChatMessage`). A plain
  text send keeps its own 2,000-character bound in `MessageSendService`.
* The receiver refuses a body that starts with `FMAK1.` but does not decode.
* The local row stores only the metadata (kind, file name, byte count) in
  Room v15 (`chat_messages.attachmentKind`, `fileName`,
  `attachmentByteCount`, nullable); the bytes are re-read from the body when
  a bubble renders them. A pre-v15 row has no metadata and renders as text.
* Images are downscaled by the sending device (long edge ≤ 1,024 px, JPEG,
  quality steps down until the record fits). Voice notes are recorded as
  AMR-NB and capped at 30 seconds, which keeps their bytes under the cap at
  the chosen bit rate; they are carried as kind `2` and render as a
  play/pause row. Captions are out of scope here.

## Consequences

An attachment larger than 48 KiB is refused on the send path rather than
silently chunked; a file that big needs a multi-transfer design with its own
reassembly state, which is not built yet. Because the record is inside the
ratcheted body, attachments get the same forward secrecy the text does. The
record is not independently signed — it is authenticated together with the
whole envelope by the AEAD tag, which is enough for one sender, one
recipient, and one body.
