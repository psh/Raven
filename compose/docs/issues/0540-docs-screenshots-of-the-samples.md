---
status: open
wayfinder: research
parent: 0528
blocked_by: []
assignee: null
---

# Docs: screenshots of the samples

From [compose-raven documentation](0528-compose-raven-documentation.md).

## Question

How the guide's **Samples** page, and later the component catalogue, get pictures of compose-raven
apps that stay current:

- Can the headless host (`compose-raven-test`, `runRavenTest`) render a frame to an image, the way
  Raven's own golden-image tests do (`tests/`, `docs/images/golden_diff.png`)? With which backend,
  at what scale, and with real fonts and glass?
- If not, can a real window be captured on this Mac and on a GitHub macOS runner, and how?
- Raven MCP's UI tools: does any already return a screenshot an agent can use?
- What a capture would cost per sample, and whether pictures should be built in CI or checked in.
