# Reelief identity assets

`reelief-wordmark.svg` is the supplied outline artwork, retained without changing its lettering. `reelief-wordmark-light.svg` contains the same geometry in white ink for dark backgrounds. No external font is required.

`reelief-symbol.svg` and `reelief-symbol-light.svg` are the matching authored R symbol. `reelief-icon.svg` previews the white-on-black app icon. Android owns the final icon mask; the square SVG is not a baked launcher mask.

Generate the committed Android vector assets with:

```sh
python3 native-patches/branding/generate.py
```

The adaptive icon includes a transparent monochrome symbol layer for Nothing OS/Android themed icons. Its 76% centered scale keeps the artwork inside the adaptive safe circle. See [DESIGN.md](../../DESIGN.md) for the agreed branding direction.
