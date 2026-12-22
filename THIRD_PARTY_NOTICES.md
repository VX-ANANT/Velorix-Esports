# Third-Party Open-Source Notices & Attributions

**Application:** VeloRix Tournaments (`com.tournaments.velorix`)  
**Copyright Holder:** Anant Singh (VX-Anant / VeloRix Esports)  
**Main License:** Proprietary — All Rights Reserved ([LICENSE](./LICENSE) | [EULA.md](./EULA.md))

---

While the **VeloRix Tournaments** application, source code, branding, and visual assets are proprietary, the compiled Android APK incorporates and relies upon third-party open-source libraries, SDKs, iconography, and typography. In compliance with their respective open-source licenses (principally **Apache License 2.0** and **MIT License**), this document reproduces the applicable attributions, copyright notices, and license texts.

These attributions are also accessible directly inside the VeloRix Android app under **Profile → About → Open-Source Notices**.

---

## 1. Summary of Third-Party Components

| Component / Library | Artifact / Source | Version | License | Copyright / Author |
| :--- | :--- | :--- | :--- | :--- |
| **AndroidX Core, Lifecycle, Activity & Compose** | `androidx.core:core-ktx`, `androidx.lifecycle:*`, `androidx.activity:activity-compose`, `androidx.compose:compose-bom`, `material3`, `material-icons-extended`, `foundation` | Core `1.15.0`, Lifecycle `2.8.7`, Activity `1.10.0`, Compose BOM `2025.02.00` | Apache License 2.0 | Copyright © The Android Open Source Project (Google LLC) |
| **AndroidX Credential Manager** | `androidx.credentials:credentials`, `androidx.credentials:credentials-play-services-auth` | `1.5.0` | Apache License 2.0 | Copyright © The Android Open Source Project (Google LLC) |
| **Google Identity Services (GoogleID)** | `com.google.android.libraries.identity.googleid:googleid` | `1.1.1` | Apache License 2.0 | Copyright © Google LLC |
| **Kotlin Standard Library & Compiler Plugins** | `org.jetbrains.kotlin.*` | Kotlin `2.1.x` | Apache License 2.0 | Copyright © JetBrains s.r.o. and Kotlin Programming Language contributors |
| **Kotlinx Coroutines** | `org.jetbrains.kotlinx:kotlinx-coroutines-android`, `kotlinx-coroutines-play-services` | `1.9.0` | Apache License 2.0 | Copyright © JetBrains s.r.o. |
| **Kotlinx Serialization** | `org.jetbrains.kotlinx:kotlinx-serialization-json` | `1.7.3` | Apache License 2.0 | Copyright © JetBrains s.r.o. |
| **Firebase Android SDKs** | `com.google.firebase:firebase-bom` (`firebase-firestore`, `firebase-auth`, `firebase-ai`, `firebase-appcheck-*`) | BoM `34.11.0` | Apache License 2.0 | Copyright © Google LLC |
| **Haze (Real-Time Optical Glass & Blur)** | `dev.chrisbanes.haze:haze`, `haze-materials` ([chrisbanes/haze](https://github.com/chrisbanes/haze)) | `1.6.10` | Apache License 2.0 | Copyright © Chris Banes |
| **Coil Compose (Async Image Loading)** | `io.coil-kt:coil-compose` ([coil-kt/coil](https://github.com/coil-kt/coil)) | `2.7.0` | Apache License 2.0 | Copyright © Coil Contributors |
| **ZXing Core (QR Code Generation)** | `com.google.zxing:core` ([zxing/zxing](https://github.com/zxing/zxing)) | `3.5.3` | Apache License 2.0 | Copyright © ZXing Authors |
| **Kyant0/backdrop v2.0.0 (Vendored Liquid Glass Engine)** | Vendored source in `ui/components/backdrop/` ([Kyant0/backdrop](https://github.com/Kyant0/backdrop)) | `2.0.0` (vendored, Compose 1.7.8 compatible) | Apache License 2.0 | Copyright © 2025 Kyant0 |
| **BitChord FloatingTabBar & GlassSelectionPill** | Adapted source in `ui/components/floatingtabbar/`, `ContinuousCornerShape.kt`, `BitChordLiquidGlass.kt` ([kushagrasinghx/BitChord](https://github.com/kushagrasinghx/BitChord)) | Main branch (2026) | Open Source / Upstream Attribution | Copyright © BitChord contributors (`kushagrasinghx/BitChord`) |
| **Iconsax / Untitled UI Vector Icons** | Tactical linear/bold vector iconography | Bundled Vector Assets | Free / MIT-style Vector License | Copyright © Iconsax (Vuesax) & Untitled UI |
| **GFF Devanagari Typography** | Bundled `.ttf` display font family (`res/font/gff_devanagari_*`) | Bundled Asset | Third-Party Font Attribution | Copyright © GFF Design System / Respective Font Creators |

---

## 2. Apache License, Version 2.0

The following license text applies to all components listed above under **Apache License 2.0** (AndroidX, Jetpack Compose, Material 3, Credential Manager, Google Identity Services, Kotlin, Kotlinx Coroutines, Kotlinx Serialization, Firebase Android SDKs, Haze, Coil, ZXing Core, and applicable Kyant0 Backdrop components):

```text
                                 Apache License
                           Version 2.0, January 2004
                        http://www.apache.org/licenses/

   TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION

   1. Definitions.

      "License" shall mean the terms and conditions for use, reproduction,
      and distribution as defined by Sections 1 through 9 of this document.

      "Licensor" shall mean the copyright owner or entity authorized by
      the copyright owner that is granting the License.

      "Legal Entity" shall mean the union of the acting entity and all
      other entities that control, are controlled by, or are under common
      control with that entity.

      "You" (or "Your") shall mean an individual or Legal Entity
      exercising permissions granted by this License.

      "Source" form shall mean the preferred form for making modifications,
      including but not limited to software source code, documentation
      source, and configuration files.

      "Object" form shall mean any form resulting from mechanical
      transformation or translation of a Source form, including but
      not limited to compiled object code, generated documentation,
      and conversions to other media types.

      "Work" shall mean the work of authorship, whether in Source or
      Object form, made available under the License, as indicated by a
      copyright notice that is included in or attached to the work.

      "Derivative Works" shall mean any work, whether in Source or Object
      form, that is based on (or derived from) the Work and for which the
      editorial revisions, annotations, elaborations, or other modifications
      represent, as a whole, an original work of authorship.

      "Contribution" shall mean any work of authorship, including
      the original version of the Work and any modifications or additions
      to that Work or Derivative Works thereof, that is intentionally
      submitted to Licensor for inclusion in the Work by the copyright owner.

   2. Grant of Copyright License. Subject to the terms and conditions of
      this License, each Contributor hereby grants to You a perpetual,
      worldwide, non-exclusive, no-charge, royalty-free, irrevocable
      copyright license to reproduce, prepare Derivative Works of,
      publicly display, publicly perform, sublicense, and distribute the
      Work and such Derivative Works in Source or Object form.

   3. Grant of Patent License. Subject to the terms and conditions of
      this License, each Contributor hereby grants to You a perpetual,
      worldwide, non-exclusive, no-charge, royalty-free, irrevocable
      patent license to make, have made, use, offer to sell, sell, import,
      and otherwise transfer the Work.

   4. Redistribution. You may reproduce and distribute copies of the
      Work or Derivative Works thereof in any medium, with or without
      modifications, and in Source or Object form, provided that You
      give any other recipients of the Work or Derivative Works a copy of
      this License, retain all copyright, patent, trademark, and attribution
      notices, and state any significant changes made to the files.

   5. Submission of Contributions. Unless You explicitly state otherwise,
      any Contribution intentionally submitted for inclusion in the Work
      by You to the Licensor shall be under the terms and conditions of
      this License, without any additional terms or conditions.

   6. Trademarks. This License does not grant permission to use the trade
      names, trademarks, service marks, or product names of the Licensor.

   7. Disclaimer of Warranty. Unless required by applicable law or
      agreed to in writing, Licensor provides the Work on an "AS IS" BASIS,
      WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or
      implied, including, without limitation, any warranties or conditions
      of TITLE, NON-INFRINGEMENT, MERCHANTABILITY, or FITNESS FOR A
      PARTICULAR PURPOSE.

   8. Limitation of Liability. In no event and under no legal theory,
      whether in tort (including negligence), contract, or otherwise,
      unless required by applicable law, shall any Contributor be liable
      to You for damages, including any direct, indirect, special,
      incidental, or consequential damages of any character arising as a
      result of this License or out of the use or inability to use the Work.

   9. Accepting Warranty or Additional Liability. While redistributing
      the Work or Derivative Works thereof, You may choose to offer,
      and charge a fee for, acceptance of support, warranty, indemnity,
      or other liability obligations consistent with this License.
```

---

## 3. MIT License

The following license text applies to any third-party components, utilities, or vector iconography distributed under the **MIT License**:

```text
MIT License

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

---

## 4. Attribution Inquiries

If you are a copyright holder of a third-party library or asset and believe an attribution requires correction or update, please contact **[service.veloxyra@gmail.com](mailto:service.veloxyra@gmail.com)** and we will update this notice promptly.
