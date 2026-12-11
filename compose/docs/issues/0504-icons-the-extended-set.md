---
status: open
wayfinder: grilling
parent: 0449
blocked_by: [0502]
assignee: null
---

# Icons: the extended set

From [Compose parity: Material Icons](0449-compose-parity-material-icons.md).

## Question

Should the extended set (`Visibility`, `VisibilityOff`, … ~2,000 names × 5 styles) also ship, through
the same generator, from the same pinned repository? Release size is no obstacle:
[Icons: what a baked icon costs in a native binary](archive/0499-icons-what-a-baked-icon-costs-in-a-native-binary.md)
shows unused icons are stripped. The trade-offs are:

- **Build cost.** About 11 s to compile and a 37 MB klib per 10,000 icons.
- **Debug binaries.** About 117 bytes per linked icon, about 1.1 MB in all.
- **Repository size.** The vendored files.

If it ships, is it a module of its own, as upstream's `material-icons-extended` is? Is it in scope
now, or past the destination?
