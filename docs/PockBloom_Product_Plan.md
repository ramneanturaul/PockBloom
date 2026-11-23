# PockBloom — Product Plan & Brand Guidelines

**Versiune:** 1.0  
**Data:** 23 noiembrie 2026  
**Platformă inițială:** Android  
**Public-țintă:** adolescenți și tineri care vor să își organizeze banii și să economisească pentru obiective personale.  
**Tagline:** *Grow your money. Grow your world.*  
**Mesaj secundar:** *Budget. Save. Grow.*

## 1. Viziune și valoare oferită

PockBloom transformă gestionarea bugetului într-o experiență accesibilă, vizuală și motivantă. Aplicația îi ajută pe tineri să înțeleagă unde se duc banii, să își planifice cheltuielile și să economisească pentru lucrurile care contează pentru ei — fără rușinare, presiune sau comparații sociale nocive.

**Principii de produs:**
- **Simplu și rapid:** introducerea unei tranzacții trebuie să dureze doar câteva secunde.
- **Progres, nu perfecțiune:** accentul este pe obiceiuri sănătoase; o zi nereușită nu anulează progresul acumulat.
- **Motivație vizuală:** economiile sunt conectate la obiective concrete, ilustrate cu imagini.
- **Confidențialitate by design:** cheltuielile personale rămân private; utilizatorul controlează ce distribuie.
- **Educație, nu presiune:** aplicația îi ajută pe utilizatori să decidă mai bine, nu îi împinge să cheltuiască sau să folosească obsesiv produsul.

## 2. Module funcționale

### 2.1. Buget, venituri și calendar — MVP

**Dashboard:** sold disponibil estimat, venituri și cheltuieli lunare, progres față de buget și acces rapid la adăugarea unei tranzacții.

**Adăugare rapidă de tranzacții:** buton `+` accesibil permanent; câmpuri minime: sumă, tip (venit/cheltuială), categorie; data completată automat; descriere opțională. Ultima categorie poate fi reținută pentru a reduce numărul de atingeri.

**Calendar lunar interactiv:** marcaje vizuale pentru zile cu progres pozitiv, apropiere de limită sau depășirea bugetului; atingerea unei zile deschide tranzacțiile asociate. Culorile nu sunt singura modalitate de a comunica statusul: folosim și text/iconițe.

**Categorii configurabile cu emoji:**
- Cheltuieli: abonamente 🎵, cosmetică 💅, mâncare 🍔, ieșiri 🥂, cumpărături impulsive 🛍️; utilizatorul poate redenumi/adăuga categorii.
- Venituri: alocație, bani de buzunar, cadouri, job part-time și categorii personalizate.

**Economisire săptămânală:** obiectiv săptămânal configurabil în calendar, cu progres și posibilitate de ajustare la schimbarea veniturilor.

**Funcția „Can I afford it?”:** utilizatorul introduce prețul unui produs; aplicația compară suma cu bugetul disponibil și arată efectul asupra obiectivelor de economisire. Mesajul este orientativ, neutru și constructiv, nu un verdict absolut.

**Important:** bugetul și economiile sunt înregistrări de planificare, nu sold bancar verificat. Aplicația nu pretinde că a mutat sau blocat bani reali.

### 2.2. Vision Board și obiective — MVP

- Panou tip colaj, cu imagini alese de utilizator pentru telefon, excursie, haine etc.
- Fiecare obiectiv are titlu, fotografie, sumă țintă, sumă alocată și progres procentual.
- Utilizatorul poate aloca manual sume către obiective; alocările nu sunt transferuri de bani.
- Efecte vizuale discrete: imaginea devine mai luminoasă pe măsură ce se apropie de obiectiv; animație de celebrare când acesta este îndeplinit.
- Afișarea clară a progresului și în text, nu doar prin efecte vizuale.

### 2.3. Gamificare — MVP simplificat; extindere în V2

**În MVP:**
- Streak pentru obiceiuri sănătoase, de exemplu verificarea bugetului, înregistrarea tranzacțiilor sau respectarea unui plan flexibil, nu pentru depunerea obligatorie de bani zilnic.
- Zilele fără venituri sau fără oportunitate de economisire nu sunt penalizate automat.
- Mesaje prietenoase când un streak se întrerupe; se păstrează istoricul realizărilor și recordurile.
- Recompense virtuale simple și badge-uri pentru consecvență.

**În V2:**
- Avatar personalizabil care reflectă progresul fără a rușina utilizatorul când bugetul e depășit.
- Monede virtuale, clar separate de banii reali, care pot fi folosite doar în magazinul cosmetic din aplicație.
- Accesorii, ținute, fundaluri și animale virtuale.
- Opțional „Streak Freeze” achiziționabil exclusiv cu monedă virtuală câștigată; nu trebuie să creeze presiune financiară.

### 2.4. Pușculița de grup — V2

- Utilizatorul creează un obiectiv comun (cadou, excursie, petrecere) și invită prieteni prin link/cod.
- Membrii văd doar suma totală și contribuțiile declarate, conform setărilor grupului.
- Tranzacțiile personale, bugetele private și alte obiective nu sunt vizibile participanților.
- MVP-ul funcției sociale doar **urmărește contribuții declarate**, fără transferuri, custodie de bani, portofele electronice sau integrare cu bănci.
- Pentru minori: setări conservatoare de confidențialitate, control al invitațiilor și mecanisme de raportare/ieșire din grup.

### 2.5. Widget-uri Android — V2

- Widget pentru bugetul zilnic estimat și statusul obiceiurilor/streak-ului.
- Widget pentru obiectivul principal din Vision Board (imagine și procent progres).
- Opțiune de a ascunde sumele sensibile de pe ecranul de pornire.

## 3. Prioritizare și lansare

| Fază | Funcții | Scop |
| --- | --- | --- |
| **MVP / V1** | Onboarding simplu; buget și venituri; adăugare rapidă tranzacții; categorii emoji; calendar; economisire săptămânală; Vision Board; „Can I afford it?”; streak flexibil și badge-uri; setări de confidențialitate | Validarea utilității zilnice și a motivației pentru economisire |
| **V2** | Avatar și magazin cosmetic virtual; pușculițe de grup cu contribuții declarate; widget-uri Android; provocări opționale | Creșterea personalizării și a utilizării colaborative |
| **Ulterior, numai după validare** | Analytics avansat, lecții scurte de educație financiară, posibilă extindere iOS | Maturizarea produsului fără complexitate prematură |

**În afara MVP:** integrare bancară, plăți reale între utilizatori, publicitate comportamentală și monetizare agresivă.

## 4. Harta prototipului — 6 ecrane

1. **Dashboard:** salut, buget disponibil, cheltuieli, economii, acces la butonul `+`, progres spre obiectivul principal.
2. **Calendar:** lună cu marcaje zilnice, listă tranzacții la alegerea zilei, țintă săptămânală de economii.
3. **Add Expense:** sumă mare, alegere rapidă categorie emoji, data implicită și buton clar de salvare; comutator pentru venit.
4. **Vision Board:** carduri cu imagini, țintă și progres, acțiune „Add to goal”.
5. **Streaks & Rewards:** progresul obiceiurilor, badge-uri, mesaje pozitive și opțiuni de reluare fără vinovăție.
6. **Profile / Settings:** categorii, notificări, monedă, confidențialitate și export date.

**Navigație propusă:** bară jos cu Home, Calendar, Goals, Rewards, Profile; buton `+` pentru tranzacție rapidă.

## 5. Tonul brandului și microcopy

**Voce:** prietenoasă, optimistă, clară, încurajatoare și non-judicativă. Vorbim despre decizii și progres, nu despre eșecuri personale.

| Context | Evităm | Folosim |
| --- | --- | --- |
| Buget depășit | „Ai eșuat! Ai cheltuit prea mult.” | “You're a little over budget. Let's make a plan!” |
| Obiectiv alimentat | „Tranzacție procesată.” | “Your dream just got a little closer! 🌱” |
| Streak întrerupt | „Ți-ai pierdut toate realizările.” | “A fresh start is always possible. Your progress still counts.” |
| Cheltuială evaluată | „Nu îți permiți asta.” | “Here's how this purchase could affect your goals.” |
| Obiectiv atins | „Finalizat.” | “You did it! Your goal is blooming! 🌼” |

**Reguli:** nu folosim rușinare, comparații publice ale averii, countdown-uri agresive, notificări insistente sau promisiuni nerealiste de îmbogățire. Notificările trebuie să poată fi oprite ușor.

## 6. Brand Guidelines v1.0

**Nume de lucru:** PockBloom (Pocket + Bloom). Numele trebuie verificat înainte de lansare pentru mărci comerciale, disponibilitate domeniu și Google Play.

**Personalitate:** Friendly · Playful · Empowering · Positive.

**Logo:** buzunar stilizat din care crește o plantă, alături de o monedă; transmite creștere și economisire. Varianta completă este destinată onboarding-ului și materialelor promoționale; simbolul singur poate fi utilizat pentru pictograma aplicației.

**Paletă:**

| Culoare | Cod HEX | Rol |
| --- | --- | --- |
| Deep Plum | `#33204F` | Text, logo, elemente principale |
| Bloom Lilac | `#A98BFA` | Accent, progres, butoane |
| Fresh Mint | `#65D9AF` | Economii și realizări |
| Warm Cream | `#FAF7F2` | Fundaluri |
| Coral | `#FF8F87` | Accente și avertizări blânde |

**Fonturi propuse:** Poppins Bold pentru titluri și branding; Nunito Sans pentru text de interfață. Verificați lizibilitatea și contrastul pe ecrane mici; nu folosiți culorile ca singur semnal semantic.

**Stil UI:** carduri rotunjite, spațiere generoasă, iconițe simple, emoji-uri folosite cu măsură, animații discrete, obiective ilustrate cu imagini. Evităm ecranele încărcate.

**Reguli logo:** spațiu liber consistent în jur, păstrarea proporțiilor, fără întindere/deformare; pregătim variante pentru fundal deschis și închis. Pictograma Android va fi adaptată cerințelor Adaptive Icons.

## 7. Confidențialitate, siguranță și accesibilitate

- Date personale minime; explicații clare despre stocare și ștergere.
- Datele tranzacțiilor private implicit; control granular asupra elementelor partajate.
- Tratarea specială a conturilor minorilor în funcție de vârstă și legislația aplicabilă; verificare juridică înainte de distribuire.
- Fără acces social la solduri și tranzacții personale.
- În prima versiune: introducere manuală, fără date bancare conectate.
- Widget-urile trebuie să permită ascunderea sumelor.
- Contrast adecvat, dimensiuni scalabile ale textului, descrieri pentru cititoare de ecran și statusuri comunicate și altfel decât prin culoare.

## 8. Abordare tehnică recomandată

- **Android-only:** Kotlin + Jetpack Compose.
- **Posibil Android + iOS:** Flutter.
- **Sincronizare și funcții de grup în viitor:** backend gestionat, de exemplu Firebase, numai cu reguli stricte de autorizare și separare a datelor.
- Prototipare înaintea dezvoltării complete; modelarea tranzacțiilor, obiectivelor și alocărilor trebuie separată de elementele de gamificare.
- Exportul datelor utilizatorului și ștergerea contului trebuie luate în calcul încă din arhitectură.

## 9. Validare și indicatori de succes

**Test inițial:** 10–15 adolescenți, cu atenție la consimțământul și protecția minorilor unde se aplică. Testați prototipul înainte de a implementa toate funcțiile.

**Întrebări:**
- Reușesc să adauge o cheltuială în câteva secunde fără explicații?
- Înțeleg diferența dintre banii reali și progresul înregistrat în aplicație?
- Revin voluntar pentru a-și consulta bugetul?
- Vision Board îi ajută să conecteze economisirea cu un obiectiv real?
- Mesajele și streak-urile îi motivează fără să îi streseze?

**Metrici de urmărit:** rata de finalizare onboarding, timpul de adăugare a tranzacției, procentul de utilizatori care setează un obiectiv, reveniri săptămânale, raportări despre dificultăți/confuzie și feedback privind presiunea generată de gamificare.

## 10. Următorii pași

1. Validarea identității PockBloom cu fiica ta și cu potențiali utilizatori.
2. Testarea prototipului vizual cu cele șase ecrane.
3. Redactarea fluxurilor complete (user flows) și a criteriilor de acceptanță pentru MVP.
4. Alegerea tehnologiei (Kotlin/Compose sau Flutter) și a strategiei de date.
5. Implementarea MVP, teste de utilizabilitate și verificarea cerințelor legale înainte de publicare.

---

*Document de planificare produs — nu substituie o evaluare juridică sau o specificație tehnică completă.*
