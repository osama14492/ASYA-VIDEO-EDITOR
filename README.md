# ASYA Video Editor Pro

تطبيق مونتاج فيديو لنظام Android مبني بـ **Kotlin** و **Jetpack Compose** و **Jetpack Media3 (Transformer & ExoPlayer)**.

## المميزات المتاحة حالياً
- **مونتاج متعدد المسارات:** مسار الفيديو والصور الرئيسي (V1)، صورة داخل صورة (V2)، النصوص والملصقات (T1)، والصوت والموسيقى (A1).
- **أدوات التحرير:** قص وتقسيم وترتيب وتكرار وحذف المقاطع، تغيير السرعة، التدوير، كتم الصوت، التحكم بمستوى الصوت، وتراجع/إعادة.
- **الصوت:** إضافة أكثر من مسار صوتي، ضبط موضعه ومستواه، Fade In / Fade Out.
- **الألوان:** فلاتر سينمائية وضبط السطوع والتباين والتشبع والحرارة والفينيت والحدة.
- **النصوص والتصميم:** طبقات نصية وملصقات مع توقيت وموقع وحجم، وقوالب بمقاسات 9:16 و16:9 و1:1 و21:9.
- **التصدير:** MP4 عبر Media3 Transformer بدقة 720p و1080p و2K و4K، وبمعدل 30 أو 60 FPS، مع خيار H.265/HEVC. يعتمد الأداء والحد الأقصى العملي على قدرات الهاتف والوسائط.
- **الذكاء الاصطناعي عند الاتصال:** اقتراح ألوان، إنشاء نصوص زمنية إبداعية، ومساعد المخرج عبر Firebase AI Logic. هذه النصوص المقترحة ليست تفريغاً صوتياً تلقائياً للكلام المنطوق.

## ملاحظات تطوير مهمة
- تصدير PIP للصور والفيديو مدعوم عبر طبقات الصور ومركّب الفيديو في Media3؛ إعدادات VideoCompositorSettings ما زالت Beta وتحتاج اختباراً عملياً على أجهزة فعلية.
- إزالة الخلفية واستبدالها، تتبع الحركة، الماسكات المتقدمة، وتحريك الصور بالذكاء الاصطناعي تحتاج استكمالاً قبل اعتبارها خصائص جاهزة.
- العمل الأساسي للمونتاج والتصدير محلي على الجهاز؛ خدمات AI تحتاج اتصالاً وإعداد Firebase صالحاً.
- يجب اختبار التصدير وتشغيل الوسائط فعلياً على أجهزة Android مختلفة، خصوصاً Samsung Galaxy A25 5G، قبل إصدار نهائي تجاري.

## البناء
- افتح المستودع في Android Studio أو استخدم GitHub Actions لبناء APK Debug.
- التطبيق الحالي يستخدم توقيع Debug ثابتاً للتحديثات التجريبية؛ لا تستخدمه كتوقيع إصدار تجاري.


## تحديث 1.3
- تنظيم أدوات المحرر في نوافذ مستقلة: التايم لاين، الألوان، النصوص، الصوت، وأدوات AI.
- تبويبات الأدوات قابلة للتمرير أفقيًا لتناسب شاشات الهواتف.
- زر عام لكتم صوت الفيديو الأصلي لكل المقاطع أو إعادته.
- إضافة مسار صوت خارجي A1 مع التحكم في مستوى الصوت والتلاشي والكتم والحذف.
- التصدير يحترم مدة قص مسار الصوت البديل.
- ما زال يلزم اختبار تشغيل وتصدير فعلي على جهاز Android، خصوصًا مع مشاريع طويلة ودقات 2K/4K.

## تحديث 1.4
- إصلاح تحديث مشغلات معاينة مسارات A1 عند تعديل ملف الصوت أو نقطة البداية أو القص أو إعدادات المسار؛ لم تعد المعاينة تعتمد على معرّف المسار وحده.
- رفع رقم إصدار Android إلى 1.4 مع versionCode 5.
- ما زال يلزم اختبار تشغيل وتصدير الصوت على جهاز فعلي؛ نجاح البناء لا يغني عن الاختبار العملي.


## تحديث 1.5
- إضافة استيراد ملفات ترجمة SubRip بصيغة SRT من ذاكرة الجهاز مباشرة من نافذة النصوص.
- تحويل التوقيتات إلى طبقات ترجمة مستقلة على المسار T1 مع الحفاظ على توقيت البداية والنهاية وتعدد الأسطر.
- يعمل استيراد SRT دون اتصال بالإنترنت؛ يدعم الفواصل العشرية بالفاصلة أو النقطة، ويرتب المقاطع حسب وقت البداية.
- التحقق العملي من ملفات SRT والتصدير النهائي ما زال مطلوباً على جهاز Android فعلي.


## v1.6 — Audio editing and export correction

- Added per-track audio trimming with start/end range controls.
- Added adjustable audio fade-in and fade-out durations alongside volume and mute.
- Connected the new controls to the saved project timeline and export pipeline.
- Corrected main-video export duration to respect the selected trim range instead of the full source duration.
- AI work remains deferred until the offline editing, timeline, audio, subtitles, and export foundations are complete.
- Automated unit tests and APK build are run by GitHub Actions; real-device validation is still required.


## v1.7 — Timeline interaction and validation

- Added drag-and-drop reordering for main V1 clips; the new order is saved through the existing project repository and participates in Undo/Redo.
- Expanded CI unit-test execution to run the complete local unit-test suite instead of a single hard-coded test class.
- Added automated SRT parser coverage for comma/dot millisecond separators, multiline Arabic captions, sorting, and malformed cues.
- This release does not claim that video transitions, reverse playback, audio recording/noise reduction, or video-in-video export are complete. Those still require implementation and validation before they can be marked as finished.


## v1.8 — Timeline precision fixes

- Corrected clip hit-testing at exact cut boundaries so the playhead selects the next clip rather than the previous one.
- Drag reordering now calculates the destination using the actual widths and center positions of every clip, including mixed short and long clips.
- Added unit tests for boundary selection and variable-width drag targets.
- Transition rendering, reverse processing, audio recording/noise reduction, and video PIP export remain explicitly unfinished.


## v1.9 — Voice-over recording

- Added an in-editor microphone recording control in the Audio window.
- Requests Android microphone permission only when the user starts recording.
- Saves AAC voice-over files in the app's private files directory and adds completed recordings to the A1 audio timeline for trim, volume, fades, and export.
- Recording is stopped and recorder resources are released when the editor ViewModel is cleared.
- Requires runtime microphone permission. Noise reduction and advanced audio cleanup remain unfinished.


## v2.0 — Microphone noise suppression

- The microphone noise-suppression toggle was removed after CI confirmed that MediaRecorder does not expose the audio-session API required to attach Android NoiseSuppressor.
- Voice-over recording remains available; advanced noise cleanup is explicitly deferred until the recording pipeline uses a supported audio-session source.


## v2.1 — Recording pipeline correction

- Removed the non-functional NoiseSuppressor control rather than shipping a misleading toggle. Android MediaRecorder does not expose the audio session identifier needed by this implementation.
- Preserved voice-over recording and A1 import. Advanced noise cleanup remains on the pre-AI completion list.


## v2.2 — Video picture-in-picture export

- Added a video-only composition sequence for each V2 video overlay, preserving its timeline start and duration.
- Added Media3 VideoCompositorSettings to position, scale, and set opacity for video PIP layers while retaining image, text, and sticker overlays.
- PIP video audio is excluded from the overlay sequence so the main clip and A1 mix remain the audio sources.
- The Media3 compositor settings API is marked Beta by Android; device-level export and synchronization validation is still required.
- Added exported end-of-clip slide-left, zoom-in, and white-flash effects using per-item Media3 video effects. Crossfade remains unavailable in Media3 Composition and is hidden from the transition picker rather than presented as working.
- True reverse-video processing remains unfinished; AI remains deferred until the offline editing/export work is closed.


## v2.3 — Exported clip-end transitions

- Added real per-clip slide-left and zoom-in motion over the final 450 ms of a clip.
- Added a white-flash effect over the final 450 ms using a timestamp-scoped Media3 brightness effect.
- Hid the crossfade option from the picker because Media3 Composition currently does not support crossfading video tracks; existing saved CROSS_FADE values are preserved but export as a cut.
- True reverse-video processing remains on the pre-AI completion list.


## v2.4 — Reliable project autosave ordering

- Serialized Room project writes through a coroutine Mutex and always persists the latest in-memory project snapshot.
- Undo and Redo use the same serialized save path, reducing the chance that overlapping writes overwrite newer timeline edits.
- Projects continue to be stored locally in Room and are restored by project ID when the editor opens.


## v2.5 — Project data backup and restore foundation

- Added versioned JSON project backup export/import through Android document URIs.
- Imports always receive a fresh project ID, so restoring a backup cannot overwrite an existing project.
- Backup validation checks the format/schema and rejects oversized files.
- Important limitation: this backup contains project settings and timeline metadata only. It does not bundle source video, image, audio, voice-over, or thumbnail files. Original media URI references are preserved and may need relinking on another device.
- ViewModel entry points are ready for the editor's document-picker actions; UI wiring and device validation remain pending.
- AI remains deferred.


## v2.6 — Backup and restore UI

- Connected the project JSON backup/restore repository operations to Android's system document picker.
- Users can create a project backup file or select an existing ASYA JSON backup from the editor tools window.
- Restore creates a separate project record; it does not overwrite the currently open project.
- Media files are still referenced by their original URIs and are not embedded in this JSON backup. A portable media-bundled archive remains a separate task.


## v2.7 — Portable project archives

- Added a ZIP archive format that bundles the project timeline/settings with referenced video, image, audio, and thumbnail files.
- Added editor actions to export and restore a complete project archive. Restore copies media into app-private storage and creates a new project record; it does not overwrite the open project.
- Export fails rather than silently creating an incomplete archive if a referenced media item cannot be read.
- The earlier JSON backup remains available for lightweight metadata-only backups.
- Large archives require enough free device storage; archive import is limited to 2 GB of media.
- This does not complete reverse-video processing, advanced masks/keyframes/tracking/chroma key, speech-to-text, or true crossfade. Those remain explicitly unfinished pending dedicated implementations and device validation.


## v2.8 — Animated PIP keyframes

- Added backward-compatible transform keyframes for PIP overlays: position, size, and opacity are interpolated over time.
- Added PIP transform controls and a keyframe action in the editor tools; move the playhead, adjust the transform, and save a keyframe to animate the overlay.
- Wired keyframe interpolation into image PIP and video PIP export, and into the editor preview.
- Added unit tests for interpolation and boundary behavior.
- This does not claim completion of reverse-video processing, chroma key, advanced masks/tracking, speech-to-text, or true clip crossfade.


## v2.9 — Safer portable project archives

- Archive export now enforces the same 2 GB media limit as import, so it stops instead of producing a package larger than the supported restore limit.
- Archive restore rejects duplicate ZIP entries, repeated manifests, unexpected paths, excessive entry counts, and invalid media destinations before accepting the project.
- The archive still restores as a separate project and keeps the existing project untouched.
- These checks improve archive integrity and input safety; they do not replace real-device round-trip testing with large media and different Android document providers.
- Reverse-video processing, true crossfade, advanced masks/tracking/chroma key, and speech-to-text remain unfinished. AI remains deferred until the offline editing work is complete.


## v2.9.1 — Timeline transport, drag positioning and split-at-playhead

- Added a dedicated Stop control that pauses playback and returns the playhead to the beginning; Play/Pause continues from the current position.
- Added a timeline scissors control. It splits the selected main video clip at the playhead, or splits the selected A1 audio clip when an audio clip is selected.
- A1 audio clips and V2 PIP clips can be dragged horizontally to change their timeline start time. Their media trim and duration remain unchanged.
- V1 video clips can be dragged horizontally to reorder them; V1 remains a contiguous primary sequence and does not yet support arbitrary blank gaps between primary clips.
- Dragging and splitting are saved as project edits and participate in undo history.
- Build and automated tests must pass before distributing this version; hands-on playback/export testing is still required.


## v2.10 — Multi-video layouts and image/logo overlays

- The PIP picker now accepts multiple image/video selections in one import. Up to four additional video layers are accepted alongside the main V1 video; image/logo layers remain independently addable.
- Added persistent FREE, SIDE_BY_SIDE and GRID video composition layouts. SIDE_BY_SIDE places the main video and added video layers in equal horizontal cells; GRID arranges them in a grid. The same layout math is shared by preview and Media3 export composition.
- Added live muted preview players for video overlay layers, synchronized to the editor playhead. The main video and overlay video players remain silent in preview; audio is handled by the dedicated audio tracks.
- Image/logo layers retain individual X/Y position, size and opacity controls, and their image preview now uses fit rather than cropping the logo.
- Free layout retains individual PIP position/scale/opacity and keyframes. The four-video-overlay limit is deliberate to reduce memory pressure on mid-range phones.
- This version requires automated build/test confirmation and real-device export checks with portrait and landscape source combinations; multi-video composition is memory-intensive.
