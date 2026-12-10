I found 2 leading layout algorithms for arranging database diagrams (entity relationship diagrams, ERD): Orthogonal Layout (Topology-Shape-Metrics / Kandinsky) or Hierarchical / Layered Layout (Sugiyama Algorithm).  

The layout arranges rectangular table nodes on an invisible grid and routes foreign-key relationships strictly horizontally and vertically (at 90-degree angles) to minimize bends and edge crossings.  

Unlike standard graphs where lines attach to the center of a node, entity relationship diagram edges must attach to specific row coordinates (columns) on the left or right border of a table. Algorithms adjust table heights and relative vertical offsets so connected columns align horizontally whenever possible.

Often, after tables are positioned, a routing pass calculates paths through the whitespace channels between tables. It uses grid-based shortest-path searches (such as A* or Dijkstra) with high penalties for bends and line overlaps.

When tables vary widely in column count, post-processing algorithms like Variable Placement with Separation Constraints (VPSC) push overlapping boxes apart while preserving the relative topology produced by the initial layout.
