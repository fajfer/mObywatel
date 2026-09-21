<!--
SPDX-License-Identifier: EUPL-1.2
SPDX-FileCopyrightText: 2025-2026 Damian Fajfer <damian@fajfer.org>
-->
# mObywatel Mobile
On December 29, 2025, the publication of mObywatel's source code was announced.

What exactly did we get? In accordance with the legal obligation arising from the Act of May 26, 2023 on the mObywatel application (Journal of Laws of 2023, item 1234):

- [The code page](https://www.mobywatel.gov.pl/kod-zrodlowy-mobywatel-mobilny), which requires logging in with mObywatel/a [trusted profile](https://pl.wikipedia.org/wiki/Profil_zaufany)/a Polish bank account/eID
- A gallery for browsing some of the assets and the code itself, licensed under the ([MIT license](LICENSE.md)), limited to code concerning the design system of the mObywatel application, i.e. UI components, colours, styles, icons
- The ability to right-click is blocked, you need to use an add-on such as [Allow Right Click](https://webextension.org/listing/allow-right-click.html)

This means that things like these were not published:
- business logic, in any scope
- API, communication with other components
- authentication module
- documentation

Imagine that mObywatel is a large building complex. We were supposed to learn the secrets of this complex, and instead, we have found out what kind of paint was used to paint the facade of the building...

## Cost of the publication

According to the Ministry of Digital Affairs, the total cost of preparing and publishing the source code "in its current form" was **PLN 1,440,284.69 net** (approx. EUR 340,000).

The figure comes from the Ministry's letter of 12 May 2026 (ref. BM.WP.0122.34.2026), issued in response to a freedom of information request of 18 January 2026 and a follow-up of 26 April 2026. The Ministry did not provide a breakdown into development work, audits and infrastructure, although such a breakdown was requested.

In the same letter the Ministry also stated that:
- it is not possible to determine what percentage of the application's total code (in lines or files) has been published,
- the file `ContentView.swift` (containing only `Text("Hello, world!")`) is not compiled into the version of the application shipped to end users and is part of the design system,
- the code containing the application's actual start view "does not constitute public information",
- the legal basis for licensing is Article 15(3) of the Act on open data and re-use of public sector information (a discretionary provision); the EUPL 1.2 licence was considered and rejected.

A point-by-point discussion of the Ministry's response: [article on LinkedIn (in Polish)](https://www.linkedin.com/pulse/1-440-28469-z%25C5%2582-za-hello-world-co-ministerstwo-na-pytanie-sawicki-ohuif/).

## How to download the code yourself

| Script | Action |
|--------|--------|
| [mobywatel-downloader.user.js](mobywatel-downloader.user.js) | Downloading single/multiple files using the [Greasemonkey](https://addons.mozilla.org/pl/firefox/addon/greasemonkey/) add-on |
| [organize_files.py](organize_files.py) | Ran in the same directory as the files from the script above, it creates a directory tree |
| [clean_line_numbers.py](clean_line_numbers.py) | Cleaning line numbers from the code |


## Media publications
### Ministry of Digital Affairs published mObywatel's source code [pl]
Source: https://www.gov.pl/web/cyfryzacja/ministerstwo-cyfryzacji-opublikowalo-kod-zrodlowy-mobywatela

In accordance with the regulations, the Ministry of Digital Affairs made the source code of the mObywatel application available - thanks to this, everyone can better understand the government application that is already used by nearly 11 million Polish women and men.

The publication of information regarding the source code results from the Act of May 26, 2023 on the mObywatel application. To make this process safe, expert opinions on this matter were presented by key institutions of the national cybersecurity system – CSIRT GOV, CSIRT MON and CSIRT NASK.

The link to the mObywatel application code was posted in the Bulletin of Public Information of the Ministry of Digital Affairs.

---
### Source code of the mObywatel application [pl]
Source: https://mc.bip.gov.pl/aplikacja-mobywatel/kod-zrodlowy-aplikacji-mobywatel.html

In accordance with the legal obligation arising from the Act of May 26, 2023 on the mObywatel application (Journal of Laws of 2023, item 1234), the Ministry of Digital Affairs publishes information on the disclosure of the source code of the mObywatel application.

The Ministry of Digital Affairs, after obtaining the legally required opinions of CSIRT MON, CSIRT ABW and CSIRT NASK, made available part of the source code of the application, presenting the philosophy and coding structure. Parts of the code not disclosed to the public may contain functions of key importance to the security of the application. The published code does not contain any user data.

Access to the disclosed part of the source code of the mObywatel application is possible after confirming identity using one of the selected methods. This requirement results from the recommendations contained in the CSIRT MON opinion, regarding ensuring the criterion of user accountability.

The source code of the mObywatel application has been made available for public viewing on the website available at: https://www.mobywatel.gov.pl/kod-zrodlowy-mobywatel-mobilny

---
### We analyze the opinion of CSIRT MON on the publication of the mObywatel code [pl]
Source: https://kontrabanda.net/r/analizujemy-opinie-csirt-mon-w-sprawie-publikacji-kodu-mobywatela/

The article contains a PDF copy of the CSIRT MON opinion on the subject matter.

---
### Statement from the COI CEO regarding the MIT license
"(...) The publication of the code is based on the opinions of CSIRTs, hence this solution and the scope of the code (perhaps not so extensive). When publishing code, we should rather impose an open-source license, and MIT was chosen as the most appropriate one. Ukraine also published under a [free software] license, only they have chosen EUPL 1.2."

Radosław Maćkiewicz, CEO of Centralny Ośrodek Informatyki \
_Source: Discussion on [LinkedIn](https://www.linkedin.com/feed/update/urn:li:activity:7411457386525220866?commentUrn=urn%3Ali%3Acomment%3A%28activity%3A7411457386525220866%2C7411458791025676288%29&replyUrn=urn%3Ali%3Acomment%3A%28activity%3A7411457386525220866%2C7411470169593794560%29&dashCommentUrn=urn%3Ali%3Afsd_comment%3A%287411458791025676288%2Curn%3Ali%3Aactivity%3A7411457386525220866%29&dashReplyUrn=urn%3Ali%3Afsd_comment%3A%287411470169593794560%2Curn%3Ali%3Aactivity%3A7411457386525220866%29) ([screencap in Polish](rmackiewicz-mit.jpg)) under the post by Member of Parliament of the Republic of Poland [Michał Gramatyka](https://en.wikipedia.org/wiki/Micha%C5%82_Gramatyka)_