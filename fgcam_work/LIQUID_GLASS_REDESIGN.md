# FGCAM Liquid Glass Redesign

Applied visual refresh to the existing project (not a new project):
- App canvas is now pure black (#000000).
- Shared glass palette uses translucent white/ice-blue surfaces, fine bright rims, and subtle dark gradients.
- Shared liquidGlass modifier now has lighter transparent fills and a more visible upper specular rim.
- Feature tiles now use the shared liquid-glass surface rather than opaque charcoal cards.
- Gallery media tiles use rounded dark/glass framing.
- Existing camera toolbar, mode selector, settings sheet, PRO controls, sliders, and action buttons already use shared glass components and inherit the updated treatment.

Note: Compose's shared glass treatment is layered translucency and highlights, not true backdrop blur. A real live backdrop blur needs a separate Android-version-aware rendering implementation and device performance testing.


## Panel ALAT — glassmorphism enhancement

Panel ALAT kini menggunakan lapisan liquid-glass dengan highlight biru lembut, rim terang, tint transparan, dan shadow lebih tegas. Kartu pengaturan yang memakai panel glass juga diberi aksen glow agar hierarki panel utama dan sub-panel lebih terasa. Efek ini merupakan glassmorphism berlapis berbasis Compose; bukan backdrop blur kamera sungguhan.
