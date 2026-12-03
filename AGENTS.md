# Quest 2D design rules

- Reproduce the authorized Sketch canvas layer by layer. Match component dimensions, positions, padding, gaps, typography, colors, borders, imagery, and interaction states from the source. Use individual Sketch assets for icons and images, and keep controls interactive in Compose. Compare running views with the reference screenshots and report any differences that remain.
- Let Horizon OS apply the outer corners and clipping to every standalone 2D Activity window. Fill the Activity root edge to edge and let the system compose the glass. Use Compose shapes and borders on the controls and surfaces inside the window.
- Use the default Action button's 12 dp radius for all alert and action sheet buttons, including Cancel and Destructive, in every interaction state.
