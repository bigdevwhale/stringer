# Changelog

<!--
Telegram: end each version's section with a hidden block for the StillCraft chat. Start it with a
line "<!-- tg", then 2-4 short lines in Russian for users (what is new, what is fixed), no markdown,
then close it like any HTML comment. The release notes carry it, and the chat bot posts those lines.
-->

## [1.6.1] - 2026-12-21

### Fixed
- **The caption of a fallback (#21):** with «The or» chosen, «As in the task» fills the caption with the fallback that was shot, not the main task.

<!-- tg
Если снимали запасной вариант задания, кнопка «Как в задании» теперь подставляет в подпись именно его
-->

## [1.6.0] - 2026-12-09

### Added
- **Gentler presses (#15, #17):** a coarse, medium or fine screen, and two presses without dots – Tone and Newsprint colour.
- **Paper designs (#17):** Classic, Evening (red masthead and rules) and Bound volume (yellowed paper, brown ink).
- **Birds of the district (#13):** a new investigation, five named birds at a time; a better frame replaces the old one.
- **Investigations in colour (#14),** with a light grain.
- **Pages to the gallery (#10):** the cards are numbered and saved page by page; frames taken through the app can go to the gallery too (#9).

### Changed
- **The evening flash comes on top of the day's telegram (#11),** not in its place.
- **A frame's rubric can be changed (#18)** when the editor's didn't fit what was shot.

<!-- tg
Растр стал мягче: можно выбрать крупный, средний или мелкий, а также новые фильтры без точек – «Тон» и «Газетный цвет».
Три оформления газеты: «Классика», «Вечёрка» и «Подшивка». Рубрику кадра теперь можно сменить.
Новое расследование «Птицы района», а все расследования можно смотреть в цвете.
Молния приходит в дополнение к заданию дня. Страницы номера пронумерованы и сохраняются в галерею, снимки тоже можно сохранять туда.
-->

## [1.5.0] - 2026-11-29

### Fixed
- **A long article on the cards (#20):** «Share» and print cut it only between lines, so no line is split across two cards and lost.
- **«As in the task» (#19):** a caption left as the task no longer has the same task repeated under it.
- **Gaps on the page (#16):** a frame alone in its rubric takes the whole row, the photo on one side and the caption beside it, instead of half a row and an ad with empty space under it.
- **Cropping (#12):** a cropped frame keeps the shape it was cropped to – 4:5, 1:1, 5:4 or 3:2 – on the proof, the filed frame and the page, instead of being cut again to the page's own frame.

<!-- tg
Длинная статья в «Поделиться» и при печати больше не теряет строки на стыке карточек
Кадрирование работает: обрезанный снимок встаёт в номер в выбранной рамке
Одинокий кадр в рубрике занимает всю строку, без пустот, а подпись «как в задании» больше не дублируется
-->

## [1.4.0] - 2026-11-16

### Changed
- Sharing an issue sends a carousel of 4:5 cards (1080×1350) instead of one tall picture, which feeds shrank into an unreadable strip. Like printed sheets, the cards are cut only between blocks, each a whole page on the newsroom table, numbered so they keep the paper's order. A preview shows the cards to swipe through before they go.

<!-- tg
«Поделиться» теперь отдаёт номер карточками 4:5, как карусель для соцсетей, а не одной длинной картинкой. Перед отправкой карточки можно пролистать. Снимки и заголовки между карточками не разрезаются.
-->

## [1.3.2] - 2026-11-08

### Added
- Support Stringer: Settings → StillCraft has a fifth line, «Поддержать Внештатника · на плёнку и типографскую краску», which opens the StillCraft support page in the browser.

<!-- tg
В настройках, в блоке StillCraft, появилась строчка «Поддержать Внештатника» – на плёнку и типографскую краску.
-->

## [1.3.1] - 2026-11-08

### Fixed
- Printing or sharing a long issue no longer closes the app: the page is laid out as a picture in software, scaled down when it is very tall, and a failure says so instead of crashing. (#8)

<!-- tg
Печать и «Поделиться» для длинного номера больше не закрывают приложение.
-->

## [1.3.0] - 2026-11-08

### Added
- Cropping: «Crop» on the proof screen moves and zooms the photo under a frame in one of the paper's shapes (4:5, 1:1, 5:4, 3:2), and only what is inside goes to press. (#7)

### Fixed
- A frame shot by the «or» is captioned with the «or» itself, on its page and in the issue, instead of the main assignment. (#6)

<!-- tg
Снимок теперь можно кадрировать перед сдачей в номер: кнопка «Кадрировать» на гранке.
Если снят запасной вариант «или», в подписи и в газете теперь стоит он, а не основное задание.
-->

## [1.2.0] - 2026-11-07

### Added
- Overcast weather: "Overcast" sits next to "Sunny" when you go out, and a grey sky brings tasks of its own: low clouds, the lightest spot where the sun hides, a window lit in the middle of the day. (#3)
- Photos from the gallery: the telegram, a letter to the editor, an investigation's slot and an article can take a photo already on the phone, through the system photo picker, with no storage permission. The copy is saved without the original's metadata. (#5)

<!-- tg
В погоде появилось «Пасмурно» — и задания для серого неба.
Снимок можно взять из галереи — для телеграммы, письма в редакцию, расследования и статьи.
-->

## [1.1.2] - 2026-10-27

### Fixed
- Printing: sheets are cut only between blocks, so a photo is never split and a rubric's head never ends a sheet. Every sheet is a whole page with margins and a thin rule, and the page prints a little narrower when that saves a sheet.

<!-- tg
Печать номера стала ровнее: снимки и заголовки больше не разрезаются между листами, каждый лист — целая страница с полями.
-->

## [1.1.1] - 2026-10-27

### Added
- One frame without dots: on a filed frame, "In the issue: screened / no dots" prints that photo as shot, whatever the press setting does with the rest.

### Fixed
- The date under the masthead no longer wraps raggedly against the paper's motto: side by side when they fit, two centred lines when not.
- An article's screen is titled "Article", and an issue of text only gets its own thumbnail in the bound volume.

<!-- tg
Чёрные точки можно убрать с отдельного снимка: откройте его и выберите «В номере: Без точек».
Строка с датой под названием газеты теперь не разъезжается.
-->

## [1.1.0] - 2026-10-27

### Added
- Print the issue: a printer button on the issue page sends it to the phone's print service (or "Save as PDF"), cut into A4 sheets between frames, never across one. On Sunday the desk reminds you the issue is out.
- Photos in the paper, in settings: newsprint (black dots, as before), colour (a four-colour screen) or as shot, with no screen at all.
- Write an article: your own headline and text, with a photo or without. Articles run across the page in their own section, and one can go on the front page.

<!-- tg
Номер можно распечатать на принтере или сохранить в PDF: кнопка с принтером на странице номера.
Снимки в газете теперь могут быть цветными или без фильтра: Настройки → Снимки в газете.
Можно писать свои статьи: на главном экране «Написать статью».
-->

## [1.0.1] - 2026-10-25

### Added
- Community links in settings: report a bug, suggest an idea or follow updates through the StillCraft bot on Telegram, and the StillCraft chat.

<!-- tg skip -->

## [1.0.0] - 2026-10-22

The first issue.

- An editor's telegram before every walk: one ordinary thing to shoot, with a twist, on a telegraph form, with an «or» fallback and one swap.
- 1271 assignments in ten rubrics, in English and Russian, chosen by season, the weather you report and the evening light: three years of daily walks without a repeat.
- Frames shot with the phone's own camera, printed as a newspaper halftone, with the original one tap away; a one-line caption and the editor's mark in red pencil.
- The weekly issue as a newspaper page under your paper's masthead, shared as an image; the bound volume of every issue.
- A flash at dusk for the evening light.
- Investigations: the district's alphabet, digits 0–9, twelve doors, ten cats.
- The press card: ranks, a stamp per issue, frames by rubric.
- The district weekly or the big-city daily.
- No account, no internet, no camera permission.
