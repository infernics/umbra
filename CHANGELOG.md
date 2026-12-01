# Umbra 1.5.0 Alpha 1

## Notes organization
- Added flat user folders for notes: create, rename, delete, filter, and move one or multiple notes.
- Added multiple tags per note, tag filtering with ANY/ALL matching, and global tag rename/delete.
- Folder catalog and note folder/tag metadata are encrypted with the existing vault key and contextual AAD.
- Existing notes without folder/tag metadata remain compatible.

## Search
- Added note search across titles, full note text, tags, and folder names.
- Added case-insensitive Unicode-normalized matching, including Russian `ё`/`е` equivalence.
- Added relevance ordering, matching-fragment highlighting, and a result count.
- Improved file search to include names, extensions, MIME types, localized file kinds, and dates.
- PIN-protected note content and metadata are not exposed through search results or folder/tag filters.

## Built-in document viewer
- Added internal viewing for PDF, TXT, DOCX, and RTF.
- PDF supports page navigation and zoom; text formats support scrolling and text selection.
- Documents are not handed off to external viewer applications.

## Video playback
- Added in-app playback for common MP4, MKV, and WebM files, subject to device codec support.
- Added seeking, playback speed controls, full-screen presentation, and saved playback position.
- During playback, video data is indexed by encrypted chunk boundaries. Only requested AES-GCM-authenticated chunks are decrypted into a short-lived memory buffer; no plaintext video file is written to disk. Legacy encrypted streams are migrated using the existing migration routine before playback.

## Compatibility and security
- Preserved the existing package name and Alpha signing configuration.
- Preserved the existing encryption parameters and backup format. The encrypted notes catalog is included in existing backups as an ordinary encrypted `.enc` entry.
- Added regression tests for search normalization, file-type search, and random-access authenticated video chunk decryption.
