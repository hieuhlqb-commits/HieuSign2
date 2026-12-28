# HieuSign2

Initial Android foundation for locally managed road-sign and restriction records.

## Build
GitHub Actions builds a debug APK on pushes to `main`. Open Actions, select the latest successful run, and download the `HieuSign2-debug` artifact.

## Included
- SQLite records stored on-device.
- Add, edit and delete user-entered sign/rule records.
- Basic Android Auto template list.
- Simple saved appearance preference.

## Not yet implemented
This is a buildable starter, not the finished product. Nationwide verified sign datasets, online/offline map integration, GPS proximity alerts, full customization, user-confirmed learning workflow, and production Android Auto navigation still require implementation. User corrections must remain separate from official data until verified.
