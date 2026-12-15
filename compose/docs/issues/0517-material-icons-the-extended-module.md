---
status: open
blocked_by: [0523]
---

# Material Icons: the extended module

Build `compose-raven-material-icons-extended`, the sibling of `compose-raven-material-icons-core`,
after [Icons: the core module](archive/0523-icons-the-core-module.md). It uses the same generator over the extended drawables at the same pin,
downloaded at build time from a manifest as [Icons: download the drawables at build time](archive/0525-icons-download-the-drawables-at-build-time.md) does for core. The yardstick finds 23 of about 95 icon-using files reaching past core, for 64 names.
[Icons: the extended set](archive/0504-icons-the-extended-set.md) ruled it out of
[Compose parity: Material Icons](maps/0449-compose-parity-material-icons.md)'s destination and leaves
nothing to decide: list the files in a manifest, add the module, and add a THIRD_PARTY row.
