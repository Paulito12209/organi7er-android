# Kalender-Synchronisation und Veröffentlichung im Play Store

Stand der Recherche: **1. Dezember 2026**. Google ändert Abläufe und Konsolen-Menüs regelmäßig. Vor jedem Schritt lohnt ein Blick in die verlinkten Quellen am Ende.

> **Kein Rechtsrat.** Dieses Dokument fasst öffentlich zugängliche Informationen und Erfahrungswerte zusammen. Für die finale Datenschutzerklärung, die Impressumsfrage und die Lizenzwahl solltest du eine Anwältin oder einen Anwalt (z. B. mit Schwerpunkt IT-Recht) drüberschauen lassen.

Markierungen im Text:

- ✅ **geprüft**: in der offiziellen Google- oder Android-Doku vom Recherchedatum nachgelesen
- ⚠️ **unsicher**: nicht eindeutig belegt, aus Erfahrung oder Auslegung, bitte selbst prüfen

---

## 0. Kurzfassung

1. Die App bleibt **rein lokal**: kein eigener Server, keine eigene Datenbank in der Cloud. Kalenderdaten kommen direkt von Google aufs Gerät und liegen dort in Room.
2. Start mit **nur Lesen** (Google Calendar API, ein enger Lese-Scope). Zwei-Wege-Sync kommt später.
3. Kalender-Scopes sind bei Google **sensible Scopes**. Für eine öffentliche App brauchst du daher eine **Google-Verifizierung** (Begründung, Demo-Video, Homepage, Datenschutzerklärung, Domain-Nachweis). Dauer laut Google bis zu etwa 10 Tage.
4. Eine **CASA-Sicherheitsprüfung** ist nach aktueller Google-Doku nur für **eingeschränkte (restricted) Scopes** und nur bei Datenzugriff über Server nötig. Für Organi7er also voraussichtlich **nicht**.
5. Du brauchst **keine Lizenz** für eine Datenschutzerklärung. Du brauchst aber eine **Datenschutzerklärung unter einer öffentlichen URL** (Google und Play verlangen das).
6. Im Play Store kommen hinzu: Data-safety-Formular, Inhaltseinstufung, Zielgruppe und, weil dein Entwicklerkonto ein privates Konto ist, eventuell ein **geschlossener Test mit 12 Personen über 14 Tage**, bevor du in die Produktion darfst.

---

## 1. Architektur und Datenfluss

### 1.1 Grundidee

```
┌──────────────────────── Android-Gerät ────────────────────────┐
│                                                               │
│  Organi7er UI ──► Repository ──► Room (lokale Kopie)          │
│                       │                                       │
│                       ▼                                       │
│              CalendarSyncWorker (WorkManager)                 │
│                       │  Access-Token (1 h gültig)            │
│                       ▼                                       │
│              AuthorizationClient (Google Play Services)       │
└───────────────────────┬───────────────────────────────────────┘
                        │ HTTPS, direkt
                        ▼
              Google Calendar API (googleapis.com)
```

- **Google ist die Quelle der Wahrheit.** Organi7er hält nur eine lokale Kopie in Room, damit die App offline schnell ist.
- **Kein eigener Server.** Es gibt keinen Ort, an dem du Kalenderdaten von Nutzern siehst oder speicherst. Das vereinfacht Datenschutz, Verifizierung und Play-Angaben enorm.
- **WorkManager** (ist schon im Projekt) holt periodisch Änderungen. Die Calendar API unterstützt **Sync-Tokens** (`syncToken`), sodass nach dem ersten Abruf nur noch Änderungen übertragen werden.

### 1.2 Die drei Ausbaustufen (aus dem Gespräch vom 30.11.2026)

| Option | Was | Login | Google-Verifizierung | Aufwand |
|---|---|---|---|---|
| 1. ICS-Link-Import | Nutzer kopiert die „geheime iCal-Adresse“ seines Kalenders in die App, die App liest sie regelmäßig | keiner | nicht nötig | klein |
| 2. Calendar API, nur lesen | Login mit Google, App liest Termine | OAuth | ja (sensibler Scope) | mittel |
| **3. Zwei-Wege-Sync** | Termine auch in der App anlegen und ändern | OAuth | ja (sensibler Scope, Schreibrechte) | groß (Konflikte, Löschungen, Wiederholungen) |

**Empfehlung: mit Option 2 starten.** Option 1 kann zusätzlich als „Notlösung ohne Login“ bleiben. Option 3 erst, wenn Option 2 stabil läuft, denn ein Wechsel auf Schreib-Scopes heißt: Verifizierung erneut anstoßen.

### 1.3 Login-Weg auf Android ✅

Google trennt zwei Dinge strikt:

- **Anmeldung (Authentifizierung)**: „Wer bist du?“ → **Credential Manager** mit „Sign in with Google“. Für Organi7er eigentlich nicht nötig, weil du keine eigenen Nutzerkonten hast.
- **Autorisierung**: „Darf die App deinen Kalender lesen?“ → **`AuthorizationClient`** aus Google Play Services (`com.google.android.gms:play-services-auth`).

Ablauf mit `AuthorizationClient`:

1. `AuthorizationRequest` mit den benötigten Scopes bauen.
2. `Identity.getAuthorizationClient(activity).authorize(request)` aufrufen.
3. Liefert das Ergebnis `hasResolution() == true`, den mitgelieferten `PendingIntent` starten. Dann erscheint der Google-Zustimmungsdialog.
4. Sonst ist die Berechtigung schon erteilt, und das Ergebnis enthält direkt ein **Access-Token** (ca. 1 Stunde gültig).
5. Wenn das Token abläuft, einfach `authorize()` erneut aufrufen. Bei bereits erteilter Zustimmung kommt ohne Dialog ein neues Token.

**Wichtige Korrektur zum bisherigen Chat:** Dort war die Rede davon, Tokens im Android Keystore zu speichern. Google rät in der Android-Doku ausdrücklich davon ab, **Refresh-Tokens auf dem Gerät** zu speichern. Refresh-Tokens sind für Apps mit eigenem Server gedacht (`getServerAuthCode()`). Weil Organi7er keinen Server hat, reicht: Access-Token nur im Speicher halten und bei Bedarf über `authorize()` neu holen. Im Keystore oder in DataStore musst du höchstens speichern, *dass* der Nutzer verbunden ist und welche Kalender er ausgewählt hat.

**AppAuth** (die Open-Source-Bibliothek für OAuth über den Browser) ist eine Alternative, falls du Google Play Services vermeiden willst (z. B. für Geräte ohne Google-Dienste). Für eine Play-Store-App ist `AuthorizationClient` der einfachere und von Google empfohlene Weg. Das alte **Google Sign-In for Android (`GoogleSignIn`)** führt Google inzwischen unter „Legacy APIs“, bitte nicht mehr neu verwenden.

### 1.4 OAuth-Client-ID: Paketname und SHA-1 ✅

Für Android legst du in der Google Cloud Console eine **OAuth-Client-ID vom Typ „Android“** an. Dafür brauchst du:

- **Paketname:** `app.organi7er` (steht so in `app/build.gradle.kts` als `applicationId`)
- **SHA-1-Fingerabdruck** des Signaturschlüssels

Es gibt dabei eine typische Falle: Es gibt mehrere Schlüssel, und **jeder braucht eine eigene Android-Client-ID** (gleicher Paketname, anderer SHA-1):

| Schlüssel | Wofür | SHA-1 woher |
|---|---|---|
| Debug-Keystore | Entwicklung in Android Studio | `./gradlew signingReport` |
| Upload-Key | du signierst das App-Bundle für den Upload | `keytool -list -v -keystore upload.jks` |
| **App-Signaturschlüssel von Google Play** | Google signiert die App neu, bevor Nutzer sie bekommen | Play Console → Test und Release → App-Integrität → App-Signatur |

⚠️ Wird der Play-Signaturschlüssel vergessen, funktioniert der Login in der Entwicklung, aber **nicht in der aus dem Play Store installierten App**. Das ist der häufigste Fehler bei diesem Thema.

### 1.5 Scope-Wahl ✅ / ⚠️

Google verlangt, den **engsten Scope** zu nehmen, der für die Funktion reicht, und das in der Verifizierung zu begründen. Laut Calendar-API-Doku gibt es u. a.:

| Scope (`https://www.googleapis.com/auth/…`) | Bedeutung |
|---|---|
| `calendar.calendarlist.readonly` | Liste der abonnierten Kalender sehen |
| `calendar.events.readonly` | Termine in allen Kalendern sehen |
| `calendar.events.owned.readonly` | Termine nur in eigenen Kalendern sehen |
| `calendar.readonly` | Kalender und Termine sehen und herunterladen |
| `calendar.events` | Termine in allen Kalendern sehen **und bearbeiten** |
| `calendar` | Vollzugriff inkl. Teilen und Löschen von Kalendern |

Vorschlag für Option 2: **`calendar.calendarlist.readonly` + `calendar.events.readonly`** (statt `calendar.readonly`). Damit kann der Nutzer Kalender auswählen und deren Termine lesen, mehr nicht. Für Option 3 später `calendar.events`.

⚠️ Die Calendar-Doku selbst sagt nicht, welcher Scope „sensibel“ oder „eingeschränkt“ ist. Google nennt „Termine in Google Kalender lesen“ als Beispiel für einen **sensiblen** Scope. Die genaue Einstufung zeigt dir die Cloud Console, sobald du die Scopes unter „Datenzugriff“ hinzufügst. Nach allem, was bekannt ist, sind Kalender-Scopes **sensibel, nicht eingeschränkt** (eingeschränkt sind vor allem Gmail- und manche Drive-Scopes). Bitte beim Anlegen in der Console bestätigen.

---

## 2. Schritt-für-Schritt-Checkliste

### Phase A: Google Cloud einrichten (einmalig)

- [ ] Unter [console.cloud.google.com](https://console.cloud.google.com) ein neues Projekt anlegen, z. B. „Organi7er“.
- [ ] **Google Calendar API** aktivieren (APIs & Dienste → Bibliothek).
- [ ] **Google Auth Platform → Branding**: App-Name „Organi7er“, Support-E-Mail, Logo (optional, ein Logo löst aber zusätzliche Markenprüfung aus), Link zu Homepage und Datenschutzerklärung, autorisierte Domain.
- [ ] **Zielgruppe (Audience)**: Nutzertyp **„Extern“** wählen. Nicht „Persönlich“: Dieser Typ braucht zwar keine Verifizierung, ist aber auf das Google-Konto beschränkt, das das Projekt angelegt hat, und lässt sich laut Google später nicht ändern.
- [ ] **Datenzugriff (Data Access)**: die Scopes aus Abschnitt 1.5 eintragen. Die Console zeigt hier an, ob sie sensibel sind.
- [ ] **Clients**: Android-Client-IDs anlegen, zuerst für den Debug-SHA-1 (siehe 1.4).

### Phase B: Entwickeln im Testmodus ✅

- [ ] Veröffentlichungsstatus bleibt **„Testing“**.
- [ ] Eigene Google-Konten und die von Testpersonen als **Testnutzer** eintragen. Limit: **100 Testnutzer** pro Projekt.
- [ ] Wissen: Im Testmodus **laufen Berechtigungen nach 7 Tagen ab**. Testpersonen müssen sich dann neu verbinden. Das ist normal und kein Bug.
- [ ] Testpersonen sehen einen Warnhinweis, dass die App noch nicht geprüft ist.
- [ ] Sync-Logik bauen: Kalenderliste laden, Auswahl speichern, Termine mit `syncToken` inkrementell holen, in Room ablegen, „Verbindung trennen“ löscht lokale Kopie.

### Phase C: Vorbereitung auf Produktion

- [ ] **Öffentliche Homepage** einrichten (siehe Abschnitt 4.4). Sie muss die App beschreiben, darf keine reine Login-Seite sein und muss auf die Datenschutzerklärung verlinken.
- [ ] **Datenschutzerklärung** auf derselben Domain veröffentlichen.
- [ ] **Domain** in der [Google Search Console](https://search.google.com/search-console) bestätigen, mit einem Konto, das Inhaber oder Bearbeiter des Cloud-Projekts ist.
- [ ] In der App einen gut sichtbaren **Hinweis vor dem Login** einbauen: was gelesen wird, wofür, dass nichts das Gerät Richtung eigener Server verlässt.
- [ ] Release-Signatur einrichten: Upload-Key erzeugen, **Play App Signing** aktivieren, danach SHA-1 des **Play-Signaturschlüssels** als weitere Android-Client-ID eintragen.

### Phase D: Google-Verifizierung (Details in Abschnitt 3)

- [ ] Markenverifizierung (Branding) veröffentlichen lassen.
- [ ] Datenzugriff-Verifizierung beantragen: Begründung je Scope, Demo-Video.
- [ ] Auf Rückfragen per E-Mail reagieren.
- [ ] Nach Freigabe Status auf **„In production“** stellen.

### Phase E: Play Store (Details in Abschnitt 5)

- [ ] App in der Play Console anlegen, Store-Eintrag, Data-safety-Formular, Inhaltseinstufung, Zielgruppe usw.
- [ ] Geschlossenen Test starten (ggf. 12 Personen, 14 Tage).
- [ ] Produktionszugang beantragen und veröffentlichen.

**Reihenfolge-Tipp:** Phase D und der geschlossene Test aus Phase E können parallel laufen. Testpersonen im geschlossenen Play-Test müssen solange auch als OAuth-Testnutzer in der Cloud Console stehen, sonst können sie sich nicht verbinden.

---

## 3. Google-Verifizierung

### 3.1 Wann ist sie nötig? ✅

Sobald die App für die Öffentlichkeit gedacht ist und sensible Scopes nutzt. Ausnahmen laut Google:

- **Nur für dich** oder wenige Personen, die du persönlich kennst
- App bleibt im Status **„Testing“** (dann max. 100 Testnutzer, 7-Tage-Ablauf)
- Nur interne Nutzung in einer Google-Workspace-Organisation
- Nutzertyp „Persönlich“ (nur das eigene Konto)

Für „jeder Mensch kann seinen Kalender verbinden“ greift keine Ausnahme. **Verifizierung ist also Pflicht.**

### 3.2 Was passiert ohne Verifizierung? ✅

Stellst du ohne Verifizierung auf „In production“, sehen Nutzer den Warnbildschirm „**Diese App wurde nicht von Google überprüft**“. Zusätzlich gilt eine Obergrenze von **100 neuen Nutzern insgesamt**, gezählt über die **gesamte Lebensdauer des Projekts**, nicht zurücksetzbar. Das ist das „100-Nutzer-Limit“ aus dem Chat, und es ist strenger als gedacht: Es ist kein Monatslimit, sondern eine Lebenszeitgrenze.

### 3.3 Was du einreichen musst ✅

1. **Markenverifizierung (Branding)**: App-Name, Logo, Homepage, Datenschutz-Link, autorisierte Domain. Die automatische Prüfung dauert laut Google meist wenige Minuten. Sie muss abgeschlossen sein, bevor die Datenzugriff-Prüfung beantragt werden kann.
2. **Begründung pro Scope**: wofür die App den Scope braucht und **warum ein engerer Scope nicht reicht**.
3. **Demo-Video** auf YouTube, Sichtbarkeit „Nicht gelistet“. Es muss zeigen:
   - den kompletten OAuth-Ablauf, **auf Englisch** (Gerätesprache für die Aufnahme umstellen)
   - den App-Namen auf dem Zustimmungsbildschirm
   - die OAuth-Client-ID (bei Web-Apps in der Adressleiste; bei Android-Apps ⚠️ zeigt Google keine Adressleiste, hier hilft erfahrungsgemäß, die Client-ID zusätzlich einzublenden oder in der Beschreibung zu nennen)
   - wie die App jeden Scope nutzt (Kalender auswählen, Termine erscheinen in Organi7er)
4. **Homepage** auf einer **eigenen, verifizierten Domain**, mit Beschreibung der App und Link zur Datenschutzerklärung.
5. **Datenschutzerklärung** auf derselben Domain, identischer Link auf Homepage und Zustimmungsbildschirm. Sie muss beschreiben, wie die App Google-Nutzerdaten **abruft, nutzt, speichert und weitergibt**.
6. **Domain-Nachweis** über die Google Search Console.

### 3.4 Dauer ✅ / ⚠️

- Laut Google: Prüfung sensibler Scopes **bis zu 10 Tage**.
- ⚠️ Aus Entwicklerberichten: Bei Rückfragen (z. B. Video unklar, Datenschutzerklärung zu allgemein) kann es mehrere Runden und Wochen dauern. Plane 2 bis 4 Wochen Puffer.

### 3.5 CASA-Sicherheitsprüfung ✅

Die jährliche **Sicherheitsprüfung (CASA, Cloud Application Security Assessment)** gilt laut Google für Apps mit **eingeschränkten (restricted) Scopes**, und auf der Seite zur Prüfung eingeschränkter Scopes zusätzlich nur, wenn die App Daten **über einen eigenen Server** abrufen oder speichern kann.

Für Organi7er heißt das: Kalender-Scopes sind nach aktuellem Stand sensibel, nicht eingeschränkt, und es gibt keinen Server. **CASA sollte also nicht nötig sein.** ⚠️ Kleiner Vorbehalt: Die „API Services User Data Policy“ spricht im Abschnitt „Secure Data Handling“ von sensiblen *und* eingeschränkten Scopes. Die eigentlichen Verifizierungsseiten sind aber eindeutig. Wenn Google im Verfahren doch eine Prüfung fordert, steht das in der Antwort-Mail.

### 3.6 Google API Services User Data Policy und „Limited Use“ ✅

Mit der Nutzung der API akzeptierst du diese Richtlinie. Die wichtigsten Punkte:

- **Nur für sichtbare Funktionen:** Kalenderdaten nur nutzen, um Funktionen bereitzustellen oder zu verbessern, die in der App klar erkennbar sind.
- **Keine Weitergabe**, außer der Nutzer will es für eine Funktion, aus Sicherheitsgründen, wegen gesetzlicher Pflichten oder bei einem Unternehmensverkauf mit Zustimmung.
- **Keine Werbung**, kein Verkauf an Datenhändler, keine Bonitätsprüfung mit den Daten.
- **Kein Mitlesen durch Menschen** ohne ausdrückliche Zustimmung (Ausnahmen: Sicherheit, Recht).
- Gilt auch für **abgeleitete, anonymisierte oder aggregierte** Daten.
- **Nur die Scopes anfordern, die jetzt gebraucht werden**, nicht „für spätere Funktionen“. Neue Scopes erst im Moment der Nutzung abfragen (inkrementelle Autorisierung).
- **Neue Nutzung = neue Zustimmung**: Ändert sich, wie die App Daten nutzt, Nutzer informieren und erneut fragen.
- **Datenschutzerklärung** muss gut sichtbar sein und vollständig beschreiben, wie die App mit Daten umgeht.

⚠️ Google schreibt auf der Policy-Seite keinen festen Pflichtsatz vor. Üblich und von Prüfern gern gesehen ist trotzdem ein Satz in der Datenschutzerklärung wie:

> *Die Nutzung und Übertragung von Informationen, die Organi7er von Google-APIs erhält, an andere Apps hält sich an die [Google API Services User Data Policy](https://developers.google.com/terms/api-services-user-data-policy), einschließlich der Anforderungen zur eingeschränkten Nutzung (Limited Use).*

(Englisches Original, das viele Apps verwenden: *„Organi7er's use and transfer to any other app of information received from Google APIs will adhere to the Google API Services User Data Policy, including the Limited Use requirements.“*)

Für Organi7er unproblematisch: Es gibt keine Werbung, keinen Server, keine Weitergabe.

---

## 4. Datenschutz

### 4.1 Brauchst du eine „Lizenz“ für den Datenschutz?

**Nein.** Es gibt keine Lizenz, Genehmigung oder Anmeldung, die man für eine Datenschutzerklärung „besorgen“ muss. Was du brauchst:

1. eine **Datenschutzerklärung** als Text, öffentlich erreichbar per URL
2. eine App, die sich an das hält, was dort steht

Das reicht rechtlich und für Google. Deine Idee, „ich schreibe rein, dass die App mit einer Drittanbieter-Schnittstelle arbeitet und ich nichts tracke“, ist der richtige Kern. Sie muss nur etwas ausführlicher sein (siehe 4.2).

### 4.2 Pflichtinhalte nach DSGVO (Art. 13) für Organi7er

⚠️ Ob du für Daten, die nur auf dem Gerät des Nutzers liegen, überhaupt „Verantwortlicher“ im Sinne der DSGVO bist, ist juristisch nicht ganz eindeutig. Google und Play verlangen die Erklärung aber ohnehin, also schreib sie so, als wärst du es.

Eine Datenschutzerklärung für Organi7er sollte enthalten:

1. **Verantwortlicher**: Name und Kontaktmöglichkeit (E-Mail; ⚠️ eine ladungsfähige Anschrift ist nach DSGVO üblich, siehe auch Impressum in 4.5).
2. **Welche Daten die App verarbeitet**:
   - lokal eingegebene Aufgaben, Termine, Notizen (nur auf dem Gerät)
   - bei Kalenderverbindung: Kalenderliste und Termine aus Google Kalender, nur lesend
   - kein Konto bei dir, keine Analyse, kein Tracking, keine Werbung, keine Absturzberichte an dich (falls das so bleibt)
3. **Zweck**: Anzeige der Google-Termine in Organi7er.
4. **Rechtsgrundlage**: ⚠️ typischerweise Art. 6 Abs. 1 lit. b DSGVO (Bereitstellung der vom Nutzer gewünschten Funktion) bzw. lit. a (Einwilligung über den Google-Zustimmungsdialog). Bitte anwaltlich bestätigen lassen.
5. **Speicherort und Dauer**: nur auf dem Gerät, in der lokalen App-Datenbank; gelöscht beim Trennen der Verbindung, beim Löschen der App-Daten oder bei Deinstallation.
6. **Empfänger und Drittanbieter**:
   - **Google** (Google Calendar API, Google Play Services für die Anmeldung). Die Daten fließen direkt zwischen Gerät und Google, nicht über dich. Verweis auf die [Google-Datenschutzerklärung](https://policies.google.com/privacy).
   - **Google Play** für Download und Updates (Google verarbeitet dabei eigene Daten in eigener Verantwortung).
   - ⚠️ Drittlandübermittlung: Google ist ein US-Unternehmen. Hinweis auf das EU-US Data Privacy Framework ist üblich.
7. **Kein Tracking**: ausdrücklich sagen, dass keine Analyse- oder Werbe-SDKs eingebunden sind.
8. **Widerruf**: Verbindung in der App trennen und/oder Zugriff unter [myaccount.google.com/permissions](https://myaccount.google.com/permissions) entziehen.
9. **Betroffenenrechte**: Auskunft, Berichtigung, Löschung, Einschränkung, Datenübertragbarkeit, Widerspruch, Widerruf der Einwilligung (Art. 15 bis 21 DSGVO).
10. **Beschwerderecht** bei einer Datenschutz-Aufsichtsbehörde (z. B. der deines Bundeslandes).
11. **Limited-Use-Satz** aus Abschnitt 3.6.
12. **Datenschutz der Website selbst**: Wenn die Seite auf GitHub Pages liegt, protokolliert GitHub IP-Adressen der Besucher. Das gehört in einen eigenen kurzen Abschnitt.
13. **Stand / Datum** der Erklärung.

Generatoren wie die von e-recht24 oder Dr. Schwenke können als Grundgerüst dienen. Die App-spezifischen Teile (Punkte 2, 5, 6, 8, 11) musst du aber selbst ergänzen.

### 4.3 „Es werden keine Daten getrackt“

Das ist eine starke und gute Aussage, aber sie muss **technisch stimmen**. Vor Veröffentlichung prüfen:

- keine Firebase Analytics, Crashlytics oder ähnliche SDKs im Build (aktuell im Projekt: keine gefunden)
- Bibliotheken wie Coil laden nur Bilder, die die App selbst anfragt; wenn Termin-Bilder aus dem Netz kommen, das erwähnen
- Google Play Services selbst sendet Daten an Google; das liegt in Googles Verantwortung, sollte aber in Punkt 6 genannt sein

### 4.4 Wo die Seiten hosten?

**GitHub Pages** ist kostenlos und reicht für Homepage und Datenschutzerklärung (ein `docs/`-Ordner oder ein eigenes Repo, z. B. `organi7er-site`).

⚠️ **Domain-Frage:** Google verlangt eine **verifizierte eigene Domain** für Homepage und Datenschutzerklärung. Ob `paulito12209.github.io` als autorisierte Domain in der Cloud Console und in der Search Console akzeptiert wird, ist nicht eindeutig dokumentiert (`github.io` steht auf der „Public Suffix List“, das spricht eher dafür). Sicherer Weg: eine **eigene Domain** (z. B. `organi7er.app` oder `organi7er.de`, ca. 10 bis 20 € pro Jahr) kaufen und auf GitHub Pages zeigen lassen. Dann ist der Search-Console-Nachweis Standard.

### 4.5 Impressum nach DDG ⚠️

Das **Digitale-Dienste-Gesetz (DDG, § 5)** verlangt ein Impressum für „geschäftsmäßige, in der Regel gegen Entgelt angebotene digitale Dienste“.

- Eine **kostenlose App ohne Werbung und ohne kommerzielle Absicht** fällt nach verbreiteter Ansicht nicht zwingend darunter. Die Grenze ist aber unscharf. Schon Spendenlinks, In-App-Käufe oder ein Bezug zu einer beruflichen Tätigkeit können es kippen.
- **Empfehlung:** Ein Impressum auf der Homepage schadet nicht und nimmt das Risiko einer Abmahnung raus. Für Privatpersonen ist das Unangenehme die Pflicht zur ladungsfähigen Anschrift. Manche nutzen dafür einen Impressums- bzw. Postanschrift-Service.
- **Play Store:** Unabhängig vom DDG fragt Google Play nach dem **Händlerstatus** („Trader“ nach EU-Digital-Services-Act). Wer sich als Händler einstuft, dessen Adresse und Kontakt werden im Store angezeigt. Wer die App rein privat, kostenlos und nicht gewerblich anbietet, kann sich ⚠️ voraussichtlich als Nicht-Händler einstufen. Bitte im Zweifel anwaltlich klären.

---

## 5. Google Play Console

### 5.1 Neues privates Entwicklerkonto: Testpflicht ✅

Für **private (persönliche) Entwicklerkonten, die nach dem 13. November 2023 erstellt wurden**, gilt:

- Vor dem Produktionszugang muss ein **geschlossener Test** mit **mindestens 12 Testpersonen** laufen, die **14 Tage am Stück** eingetragen sind. Interner Test zählt nicht.
- Danach im Dashboard Produktionszugang beantragen (Fragen zum Test, zur App, zur Bereitschaft). Prüfung laut Google meist **bis zu 7 Tage**.

👉 **Offen:** Wann wurde dein Konto angelegt? Wenn vor dem 13.11.2023 oder als Organisationskonto, entfällt diese Hürde.

### 5.2 Pflichtangaben unter „App-Inhalte“

| Punkt | Was für Organi7er gilt |
|---|---|
| **Datenschutzerklärung** | URL ist für **jede** App Pflicht, auch ohne Datenerhebung ✅ |
| **App-Zugriff** | Hinweis für Prüfer: App funktioniert ohne Login; Kalender-Sync braucht ein eigenes Google-Konto. ⚠️ Solange OAuth im Testmodus ist, kommen Play-Prüfer nicht durch den Login. Daher Verifizierung möglichst vor dem Produktions-Release abschließen. |
| **Werbung** | „Enthält keine Werbung“ |
| **Inhaltseinstufung** | IARC-Fragebogen; Organi7er sollte „ab 0 / USK 0“ bzw. „PEGI 3“ bekommen |
| **Zielgruppe** | Empfehlung: **ab 18** oder **ab 13**. Wer Kinder unter 13 einschließt, fällt unter die strengeren „Families“-Regeln. |
| **Data safety** | siehe 5.3 |
| **Behörden-/Finanz-/Gesundheits-Apps** | nein |
| **Händlerstatus (DSA)** | siehe 4.5 |
| **Ziel-API-Level** | `targetSdk = 37` im Projekt, das erfüllt die aktuellen Anforderungen |

### 5.3 Data-safety-Formular ✅ / ⚠️

Was Google sagt:

- **„Erhoben“ (collected)** heißt: Daten **verlassen das Gerät** durch die App.
- Daten, die **nur lokal auf dem Gerät verarbeitet** werden, müssen **nicht angegeben** werden.
- Es gibt den Datentyp **„Kalendertermine“** (Termine, Notizen, Teilnehmende).
- Das Formular muss **jede** App ausfüllen, auch eine ohne Datenerhebung.

⚠️ **Auslegung für Organi7er:**

- **Option 2 (nur lesen):** Kalenderdaten fließen von Google **zum** Gerät und bleiben dort. Die App schickt nur Anfragen und das Token an Google. Nach Googles Definition spricht viel dafür, dass **keine Kalenderdaten erhoben** werden. Die vorsichtige Variante ist trotzdem, „Kalendertermine“ anzugeben, weil die Grenze nicht explizit dokumentiert ist und Prüfer Abweichungen zur OAuth-Verifizierung sehen könnten.
- **Option 3 (Zwei-Wege-Sync):** Hier verlassen Termine das Gerät Richtung Google. Dann „Kalendertermine“ als **erhoben** angeben.

Vorschlag für die vorsichtige Angabe:

| Frage | Antwort |
|---|---|
| Datentyp | Kalender → Kalendertermine |
| Erhoben | ja |
| Weitergegeben (shared) | nein (Google handelt als Dienst, den der Nutzer selbst verbindet; ⚠️ prüfen) |
| Nur flüchtig verarbeitet? | nein |
| Pflicht oder optional | optional (nur wenn der Nutzer den Kalender verbindet) |
| Zweck | App-Funktionalität |
| Verschlüsselt bei Übertragung | ja (HTTPS) |
| Löschung möglich | ja (Verbindung trennen / App-Daten löschen) |

Alle anderen Datentypen (Standort, Kontakte, Kennungen, Analysedaten …): **nicht erhoben**, solange keine entsprechenden SDKs eingebaut sind.

### 5.4 Store-Eintrag

- Kurzbeschreibung (80 Zeichen), Beschreibung (4000 Zeichen), App-Symbol 512×512, Feature-Grafik 1024×500, mindestens 2 Screenshots
- Kategorie: „Produktivität“
- Kontakt-E-Mail (wird öffentlich angezeigt)
- Die Store-Beschreibung sollte zur OAuth-Homepage passen (gleicher Name, gleiche Funktionen); Google vergleicht das bei der Verifizierung.

---

## 6. Lizenzen: drei verschiedene Dinge

Im Gespräch tauchte die Frage auf, ob man „eine Lizenz besorgen“ muss. Das Wort meint hier drei völlig getrennte Dinge:

### 6.1 Datenschutzerklärung → keine Lizenz

Eine Datenschutzerklärung ist ein **Informationstext**, keine Lizenz. Es gibt nichts zu beantragen oder zu kaufen (siehe 4.1).

### 6.2 Lizenz für deinen eigenen Quellcode → optional, deine Entscheidung

- Das Repo `organi7er-android` ist aktuell **öffentlich** und hat **keine LICENSE-Datei**. Rechtlich heißt das: Alle Rechte liegen bei dir, andere dürfen den Code ansehen, aber nicht verwenden, verändern oder weitergeben.
- Für die Veröffentlichung im Play Store brauchst du **keine** Lizenz für deinen eigenen Code.
- Wenn du ihn als Open Source freigeben willst, sind gängige Optionen:
  - **MIT** oder **Apache 2.0**: sehr frei, jeder darf alles, auch kommerziell
  - **GPL-3.0**: wer den Code weiterverwendet, muss seinen Code ebenfalls offenlegen
- Alternative: Repo auf **privat** stellen, wenn du den Code nicht zeigen möchtest.

### 6.3 Lizenzen der Drittbibliotheken → Pflichten einhalten

Die App nutzt Open-Source-Bibliotheken (AndroidX, Jetpack Compose, Room, WorkManager, Hilt, Kotlin Coroutines und Serialization, Coil, Haze, später Play Services Auth). Diese stehen nach meinem Kenntnisstand überwiegend unter **Apache 2.0** (⚠️ für Haze bitte im Repo der Bibliothek bestätigen). Apache 2.0 erlaubt die Nutzung in einer kostenlosen oder kommerziellen App, verlangt aber, dass **Lizenztext und Hinweise mitgeliefert** werden.

Praktische Umsetzung: In der App einen Bildschirm „**Open-Source-Lizenzen**“ einbauen, z. B. mit dem Google-Plugin `com.google.android.gms:oss-licenses-plugin` oder der Bibliothek **AboutLibraries**. Beide erzeugen die Liste automatisch aus den Gradle-Abhängigkeiten.

Dazu kommen die **Nutzungsbedingungen**, die du beim Anlegen akzeptierst (Google APIs Terms of Service, Play Developer Distribution Agreement) sowie Googles **Branding-Richtlinien** für den „Mit Google verbinden“-Button. Auch das sind keine Lizenzen zum Kaufen, sondern Regeln zum Einhalten.

---

## 7. Kosten

| Posten | Kosten |
|---|---|
| Google-Play-Entwicklerkonto | einmalig 25 USD (✅ bereits vorhanden) |
| Google Cloud Projekt + Calendar API | kostenlos im normalen Kontingent ⚠️ (Kontingente in der Console prüfen) |
| Google-Verifizierung (sensible Scopes) | kostenlos |
| CASA-Prüfung | entfällt voraussichtlich (siehe 3.5) |
| Hosting Homepage/Datenschutz (GitHub Pages) | kostenlos |
| Eigene Domain (empfohlen) | ca. 10 bis 20 € pro Jahr |
| Anwaltliche Prüfung (optional, empfohlen) | einmalig, je nach Umfang |
| Impressums-/Anschriftservice (optional) | ca. ab wenigen € pro Monat |

---

## 8. Offene Fragen, die du entscheiden musst

1. **Domain:** Eigene Domain kaufen (empfohlen) oder versuchen, mit `github.io` durch die Verifizierung zu kommen?
2. **Scopes:** Start mit `calendar.calendarlist.readonly` + `calendar.events.readonly`? Oder gleich Schreibrechte, um nur einmal verifizieren zu müssen (dann aber strengere Begründung)?
3. **Impressum:** Ja oder nein, und wenn ja, mit privater Adresse oder über einen Anschriftservice?
4. **Händlerstatus im Play Store:** Als Nicht-Händler einstufen?
5. **Quellcode-Lizenz:** Repo öffentlich mit MIT/Apache-2.0, öffentlich ohne Lizenz (Status quo), oder privat?
6. **Entwicklerkonto:** Wann angelegt? Betrifft die 12-Tester-Regel. Wer sind die 12 Testpersonen?
7. **Zielgruppe:** ab 13 oder ab 18?
8. **Option 1 (ICS-Import)** zusätzlich anbieten, damit die App auch ohne Google-Login Kalender anzeigen kann (z. B. für Nicht-Google-Kalender wie iCloud oder Outlook)?
9. **Absturzberichte:** Weiterhin komplett ohne (dann bleibt „kein Tracking“ uneingeschränkt wahr), oder z. B. Crashlytics mit Opt-in (dann Datenschutzerklärung und Data safety anpassen)?

---

## 9. Quellen (abgerufen am 01.12.2026)

**Google Calendar API und OAuth**

- Calendar API, Scopes: <https://developers.google.com/workspace/calendar/api/auth>
- Prüfung sensibler Scopes: <https://developers.google.com/identity/protocols/oauth2/production-readiness/sensitive-scope-verification>
- Prüfung eingeschränkter Scopes: <https://developers.google.com/identity/protocols/oauth2/production-readiness/restricted-scope-verification>
- Verifizierungsanforderungen (Homepage, Datenschutz, Domain): <https://support.google.com/cloud/answer/13464321>
- App zur Verifizierung einreichen: <https://support.google.com/cloud/answer/13461325>
- Zielgruppe, Testmodus, Nutzerlimit: <https://support.google.com/cloud/answer/15549945>
- Sicherheitsprüfung (CASA): <https://support.google.com/cloud/answer/13465431>
- OAuth-Verifizierungs-FAQ inkl. Scope-Liste: <https://support.google.com/cloud/answer/9110914>
- Google API Services User Data Policy: <https://developers.google.com/terms/api-services-user-data-policy>
- Überblick Produktionsreife: <https://developers.google.com/identity/protocols/oauth2/production-readiness/overview>

**Android**

- Zugriff auf Google-Nutzerdaten autorisieren (`AuthorizationClient`): <https://developer.android.com/identity/authorization>
- Datennutzung deklarieren: <https://developer.android.com/privacy-and-security/declare-data-use>

**Google Play**

- Data-safety-Abschnitt: <https://support.google.com/googleplay/android-developer/answer/10787469>
- Testanforderungen für neue private Entwicklerkonten: <https://support.google.com/googleplay/android-developer/answer/14151465>

**Recht (Deutschland/EU)**

- DSGVO Art. 13: <https://dsgvo-gesetz.de/art-13-dsgvo/>
- Digitale-Dienste-Gesetz § 5: <https://www.gesetze-im-internet.de/ddg/__5.html>
