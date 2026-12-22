# Third-party work in the Android app

- The icons in `app/src/main/res/drawable/ic_*.xml`, and the design of the menu, icon bar,
  file browser, settings and touch joystick, come from Zedex
  (https://github.com/dimitriuz/zedex), GNU General Public License version 2.
- Archives are read with Apache Commons Compress (Apache License 2.0) and XZ for Java (0BSD).
- The picture filters in `app/src/main/assets/filters` come from libretro's collection
  (https://github.com/libretro/glsl-shaders): `sharp-bilinear-simple` by rsn8887 (public domain),
  `zfast_crt` by Greg Hogan (GPL 2 or later), `crt-easymode` by EasyMode (GPL), `crt-geom` by cgwg,
  Themaister and DOLLS (GPL 2 or later) and `xbr-lv2` by Hyllian (MIT). In `xbr-lv2` the global
  constants were made constant expressions, which OpenGL ES asks for.
- The lettering of the early VIC-20 keyboard, `app/src/main/res/font/michroma.ttf`, is Michroma by
  the Michroma Project Authors (SIL Open Font License 1.1).
