// SPDX-FileCopyrightText: 2026 bartoszruta26-droid
// SPDX-License-Identifier: CC0-1.0
package pl.gov.obywatel.android

import android.content.Context
import android.app.ActivityManager
import android.os.Build
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Movie
import android.graphics.RectF
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.*
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.pow

// Visual parity: checkmark scan frame and horizontal gradient identity-card shortcut.
internal data class CredentialFieldOption(val key: String, val label: String)

internal fun credentialFieldOptions(documentKey: String): List<Pair<String, String>> {
    val subdocumentFields = churchGraphicDocumentFields(documentKey)
        .ifEmpty { familyEntityGraphicDocumentFields(documentKey) }
        .ifEmpty { officialGraphicDocumentFields(documentKey) }
    // Pola katalogowe są zapisywane w magazynie pod prefiksem doc_<id>_.
    // Używamy tych samych kluczy w edytorze, ustawieniach widoczności i podglądzie karty.
    val schemaFields = if (documentKey == GLOBAL_LEGITIMACY_APPEARANCE_KEY ||
        documentKey in setOf("bank_accounts", "rod_bank_accounts", "entity_bank_accounts")) emptyList() else
        documentEditorFieldDefinitions(documentKey).map { definition ->
            "doc_${documentKey}_${definition.key}" to definition.label
        }
    // Formularze podrzędne zachowują własne pola field_N. Nie wykluczamy
    // jednak dodatkowych, jawnie zdefiniowanych pól schematu dokumentu (doc_<id>_),
    // ponieważ niektóre dokumenty łączą oba zestawy, np. formularze orzeczeń Fundacji.
    if (subdocumentFields.isNotEmpty() || schemaFields.isNotEmpty()) {
        return (subdocumentFields + schemaFields).distinctBy { it.first }
    }

    return (when (documentKey) {
    "parliament" -> listOf(
        "mpCardNumber" to "Numer ewidencyjny legitymacji", "mpTerm" to "Kadencja",
        "mpDistrict" to "Okręg wyborczy", "mpStart" to "Data rozpoczęcia mandatu",
        "mpEnd" to "Data zakończenia mandatu", "mpCardIssueDate" to "Data wydania legitymacji",
        "mpIssuer" to "Organ / osoba wystawiająca", "mpStatus" to "Status legitymacji",
        "mpMandateSource" to "Źródło potwierdzenia mandatu", "mpOathDate" to "Data złożenia ślubowania",
        "mpOathPlace" to "Miejsce / okoliczności wypowiedzenia ślubowania",
        "mpOathEvidence" to "Źródło potwierdzenia (np. protokół, nagranie, publikacja)"
    )
    "training" -> listOf(
        "trainingInstitution" to "Nazwa instytucji szkoleniowej",
        "trainingInstitutionAddress" to "Adres instytucji",
        "trainingInstitutionRegistry" to "Numer wpisu / rejestru instytucji (jeśli dotyczy)",
        "trainingCardNumber" to "Numer legitymacji uczestnika",
        "trainingCourseName" to "Nazwa kursu / kierunek kształcenia",
        "trainingCourseCode" to "Symbol lub numer kursu",
        "trainingStartDate" to "Data rozpoczęcia kursu",
        "trainingEndDate" to "Planowana data zakończenia kursu",
        "trainingIssueDate" to "Data wydania legitymacji",
        "trainingValidUntil" to "Ważna do",
        "trainingStatus" to "Status uczestnictwa",
        "trainingIssuer" to "Osoba upoważniona do wystawienia",
        "trainingSignature" to "Imię i nazwisko / podpis wystawcy",
        "trainingCompletionDate" to "Rzeczywista data ukończenia kursu",
        "trainingHours" to "Liczba godzin kształcenia",
        "trainingAssessment" to "Zaliczenie / egzamin / wynik",
        "trainingCertificateNumber" to "Numer zaświadczenia o ukończeniu",
        "trainingForm" to "Forma kształcenia"
    )
    "professional" -> listOf(
        "professionalTitle" to "Nazwa zawodu / roli",
        "professionalNumber" to "Numer dokumentu / kwalifikacji",
        "professionalNumberType" to "Rodzaj numeru dokumentu",
        "professionalIssuer" to "Organ / wystawca",
        "professionalIssueDate" to "Data wydania",
        "professionalValidity" to "Ważny do / bezterminowo",
        "professionalSpeciality" to "Nazwa rejestru",
        "professionalRegisterUrl" to "Adres rejestru / wpisu",
        "professionalQualification" to "Zakres uprawnień / czynności",
        "professionalLegalBasis" to "Podstawa prawna / regulaminowa",
        "professionalStatus" to "Status (np. aktywny, wygasły, do weryfikacji)"
    )
    "professional_medical", "professional_education", "professional_therapeutic", "professional_other" -> listOf(
        "firstNames" to "Imiona", "lastName" to "Nazwisko", "professionalTitle" to "Tytuł / kwalifikacja",
        "professionalNumber" to "Numer dokumentu", "professionalIssuer" to "Wystawca",
        "professionalValidity" to "Termin ważności", "professionalSpeciality" to "Specjalność",
        "professionalQualification" to "Zakres kwalifikacji"
    )
    "student" -> listOf(
        "studentUniversity" to "Nazwa uczelni",
        "studentUniversityAddress" to "Adres uczelni",
        "studentUniversityId" to "Identyfikator uczelni / jednostki",
        "studentCardNumber" to "Numer legitymacji / numer albumu",
        "studentNames" to "Imię i nazwisko studenta zapisane w dokumencie",
        "studentFaculty" to "Wydział / jednostka organizacyjna",
        "studentProgramme" to "Kierunek studiów",
        "studentLevel" to "Poziom studiów",
        "studentProfile" to "Profil / forma studiów",
        "studentYear" to "Rok i semestr studiów",
        "studentAcademicYear" to "Rok akademicki",
        "studentIssueDate" to "Data wydania dokumentu",
        "studentValidity" to "Termin ważności / aktualizacji",
        "studentStatus" to "Status studenta",
        "studentIssuer" to "Osoba / jednostka wydająca"
    )
    "bank_accounts", "rod_bank_accounts", "entity_bank_accounts" -> buildList {
        val labels = listOf(
            "Nazwa własna rachunku", "Bank / instytucja prowadząca",
            "Waluta (np. PLN, EUR, USD, CHF)", "Numer rachunku / IBAN", "Kod BIC / SWIFT",
            "Posiadacz / współposiadacze", "Rodzaj rachunku", "Kraj prowadzenia rachunku",
            "Status rachunku", "Data otwarcia", "Data zamknięcia", "Cel / przeznaczenie", "Uwagi"
        )
        repeat(30) { accountIndex ->
            labels.forEachIndexed { fieldIndex, label ->
                add("account_${accountIndex}_${fieldIndex}" to label)
            }
        }
    }
    "identity" -> listOf(
        "firstNames" to "Imię / imiona", "lastName" to "Nazwisko",
        "birthDate" to "Data urodzenia", "birthPlace" to "Miejsce urodzenia",
        "citizenship" to "Obywatelstwo", "sex" to "Płeć (dane deklarowane)",
        "birthSurname" to "Nazwisko rodowe", "pesel" to "Numer PESEL",
        "idNumber" to "Numer dokumentu tożsamości", "idIssueDate" to "Data wydania",
        "idExpiryDate" to "Data ważności", "idIssuer" to "Organ wydający",
        "idStatus" to "Status dokumentu",
        "idPreviousNumber" to "Numer poprzedniego dokumentu (jeśli dotyczy)",
        "idLossOrInvalidationDate" to "Data utraty / unieważnienia"
    )
    "passport" -> listOf(
        "passportNumber" to "Numer dokumentu paszportowego",
        "passportCountry" to "Państwo wydania",
        "passportIssueDate" to "Data wydania",
        "passportExpiryDate" to "Data ważności",
        "passportIssuer" to "Organ wydający",
        "passportType" to "Rodzaj dokumentu podróży",
        "passportHolderNames" to "Imiona i nazwisko zapisane w paszporcie",
        "passportBirthPlace" to "Miejsce urodzenia",
        "passportCitizenship" to "Obywatelstwo w dokumencie",
        "passportSex" to "Płeć w dokumencie",
        "passportStatus" to "Status dokumentu",
        "passportLossDate" to "Data utraty / unieważnienia"
    )
    "family", "organization_family" -> listOf(
        "familyDocNumber" to "Numer rodowego dokumentu",
        "familyName" to "Nazwa rodu",
        "familyLine" to "Linia / gałąź rodu",
        "familyRole" to "Miejsce w strukturze rodu",
        "familyRegistry" to "Osoba lub organ prowadzący ewidencję",
        "familyIssueDate" to "Data sporządzenia",
        "familyExpiryDate" to "Data przeglądu / aktualizacji wpisu",
        "familySource" to "Podstawa wpisu / dokument źródłowy",
        "familyRegistryPlace" to "Miejsce prowadzenia ewidencji",
        "familyResidence" to "Miejsce zamieszkania (wpis dobrowolny)",
        "familyFatherLine" to "Linia rodowa ojca",
        "familyMotherLine" to "Linia rodowa matki",
        "familyNotes" to "Uwagi ewidencyjne",
        "familyHolderSignature" to "Imię i nazwisko posiadacza / podpis",
        "familyRegistrarSignature" to "Imię i nazwisko wystawcy / podpis"
    )
    "disability" -> listOf(
        "disabilityAuthorityName" to "Nazwa organu / podmiotu / wystawcy",
        "disabilityIssuerName" to "Imię, nazwisko lub nazwa wystawcy",
        "disabilityCounty" to "Powiat / miasto na prawach powiatu",
        "disabilityLegalBasis" to "Podstawa prawna / cel wydania",
        "disabilityLegalProvision" to "Przepis określający skutki lub równoważność",
        "disabilityEquivalentEffect" to "Zakres uznania / równoważności",
        "disabilityFoundationName" to "Fundacja / podmiot prowadzący",
        "disabilityFoundationStatute" to "Podstawa statutowa / uchwała fundacji",
        "disabilityFoundationLegalBasis" to "Podstawa prawna i regulacyjna wskazana przez wystawcę",
        "disabilityMedicalQualification" to "Zawód / kwalifikacje osoby wystawiającej",
        "disabilitySelfDeclarationDate" to "Data złożenia oświadczenia",
        "disabilitySelfDeclarationBasis" to "Podstawa i cel oświadczenia",
        "disabilityDecisionNumber" to "Numer orzeczenia / rozstrzygnięcia",
        "disabilityDecisionDate" to "Data wydania",
        "disabilityDecisionPlace" to "Miejsce wydania",
        "disabilityPersonName" to "Osoba, której dotyczy orzeczenie",
        "disabilityBirthDate" to "Data urodzenia",
        "disabilityPeselOrId" to "PESEL / identyfikator ewidencyjny",
        "disabilityCategory" to "Kategoria",
        "disabilityDegree" to "Stopień niepełnosprawności",
        "disabilityCauseCodes" to "Symbole przyczyn (maks. 3 w orzeczeniu powiatowym)",
        "disabilityValidity" to "Okres, na jaki ustalono status",
        "disabilityFromDate" to "Data, od której ustalono niepełnosprawność",
        "disabilityEmployment" to "Wskazania dotyczące zatrudnienia",
        "disabilityTraining" to "Wskazania dotyczące szkolenia",
        "disabilityTherapy" to "Terapia zajęciowa / rehabilitacja",
        "disabilityAssistiveDevices" to "Przedmioty ortopedyczne / środki pomocnicze",
        "disabilityCare" to "Opieka / pomoc innej osoby",
        "disabilityMobility" to "Środowiskowy system wsparcia",
        "disabilityParking" to "Wskazania dotyczące karty parkingowej",
        "disabilityAssessmentMethod" to "Metoda oceny (np. ICF)",
        "disabilityWhodasScore" to "WHODAS 2.0 — wynik / data oceny",
        "disabilityMedicalAssessment" to "Lekarz / osoba dokonująca oceny",
        "disabilityPanelMembers" to "Skład zespołu / osoby uczestniczące w ocenie",
        "disabilityChairperson" to "Przewodniczący zespołu",
        "disabilitySignature" to "Osoba podpisująca / zatwierdzająca",
        "disabilityAppealInfo" to "Tryb odwołania / weryfikacji",
        "disabilityApplicationDate" to "Data złożenia wniosku",
        "disabilityCaseNumber" to "Numer sprawy",
        "disabilityDeliveryDate" to "Data doręczenia rozstrzygnięcia",
        "disabilityDecisionType" to "Rodzaj rozstrzygnięcia",
        "disabilityAppealOutcome" to "Wynik odwołania / sprzeciwu",
        "disabilityDuplicateInfo" to "Duplikat / zmiana dokumentu",
        "disabilitySourceAttachment" to "Nazwa / opis dokumentu źródłowego"
    )
    "church", "church_bishop", "church_archbishop", "church_cardinal", "church_abbot", "church_minister", "church_missionary" -> listOf(
        "firstNames" to "Imiona", "lastName" to "Nazwisko", "churchRole" to "Posługa / godność",
        "churchDocumentNumber" to "Numer dokumentu", "churchIssueDate" to "Data wydania",
        "churchValidity" to "Okres obowiązywania", "churchIssuer" to "Wystawca"
    )
    "organization_foundation", "organization_association", "organization_church", "organization_company", "entity", "business", "registry" -> listOf(
        "entityName" to "Nazwa podmiotu", "entityKrs" to "Numer KRS", "entityNip" to "NIP",
        "entityRegon" to "REGON", "entityRepresentative" to "Reprezentant"
    )
    "loyalty_cards" -> buildList {
        repeat(25) { index ->
            val number = index + 1
            val prefix = "loyalty$number"
            add("${prefix}Store" to "Sklep / marka")
            add("${prefix}Program" to "Nazwa programu lojalnościowego")
            add("${prefix}Number" to "Numer karty nadany przez sklep")
            add("${prefix}LocalId" to "Lokalny numer ewidencyjny")
            add("${prefix}Barcode" to "Treść kodu kreskowego")
            add("${prefix}Qr" to "Treść kodu QR")
            add("${prefix}Status" to "Status karty")
        }
        add("loyaltyExtraSource" to "Źródło danych / dokument źródłowy")
        add("loyaltyExtraLegalBasis" to "Podstawa prawna / regulaminowa")
        add("loyaltyExtraVerifiedAt" to "Data ostatniej weryfikacji danych")
        add("loyaltyExtraVerifiedBy" to "Podmiot / osoba potwierdzająca dane")
        add("loyaltyExtraNotes" to "Adnotacje i informacje uzupełniające")
    }
    "loyalty" -> listOf(
        "loyaltyName" to "Nazwa programu", "loyaltyNumber" to "Numer karty", "loyaltyHolder" to "Posiadacz"
    )
    "children" -> listOf(
        "firstNames" to "Imiona", "lastName" to "Nazwisko", "birthDate" to "Data urodzenia",
        "childRelationship" to "Relacja", "guardianName" to "Opiekun", "childDocumentNumber" to "Numer dokumentu"
    )
    "vaccines" -> listOf(
        "firstNames" to "Imiona", "lastName" to "Nazwisko", "vaccineName" to "Preparat",
        "vaccineDate" to "Data szczepienia", "vaccineDose" to "Dawka", "vaccineBatch" to "Seria",
        "vaccineIssuer" to "Podmiot wykonujący"
    )
    "civil" -> listOf(
        "firstNames" to "Imiona", "lastName" to "Nazwisko", "civilDocumentNumber" to "Numer dokumentu",
        "civilIssueDate" to "Data sporządzenia", "civilIssuer" to "Wystawca"
    )
    "profile" -> listOf(
        "firstNames" to "Imię / imiona", "lastName" to "Nazwisko",
        "contactPhone" to "Telefon kontaktowy",
        "contactEmail" to "Adres poczty elektronicznej",
        "contactOrganization" to "Organizacja",
        "contactTitle" to "Stanowisko",
        "contactUrl" to "Strona internetowa",
        "contactAddress" to "Adres kontaktowy",
        "fatherNames" to "Imiona ojca",
        "fatherSurname" to "Nazwisko ojca",
        "motherNames" to "Imiona matki",
        "motherSurname" to "Nazwisko rodowe matki"
    )
    "birth_extract" -> listOf("civilActType" to "Rodzaj aktu", "firstNames" to "Imiona", "lastName" to "Nazwisko", "birthDate" to "Data urodzenia", "civilDocumentNumber" to "Numer aktu", "civilExtractType" to "Rodzaj odpisu", "civilIssueDate" to "Data wydania", "civilIssuer" to "Wystawca")
    "marriage_extract" -> listOf("civilActType" to "Rodzaj aktu", "spouseNames" to "Małżonkowie", "marriageDate" to "Data zawarcia małżeństwa", "civilDocumentNumber" to "Numer aktu", "civilExtractType" to "Rodzaj odpisu", "civilIssueDate" to "Data wydania", "civilIssuer" to "Wystawca")
    "death_extract" -> listOf("deceasedName" to "Osoba zmarła", "deathDate" to "Data zgonu", "civilDocumentNumber" to "Numer aktu", "civilIssueDate" to "Data wydania", "civilIssuer" to "Wystawca")
    "large_family" -> listOf("firstNames" to "Imię i nazwisko", "pesel" to "PESEL / data urodzenia", "largeFamilyNumber" to "Numer karty", "largeFamilyType" to "Typ karty", "largeFamilyIssueDate" to "Data wydania", "largeFamilyExpiry" to "Ważna do", "issuer" to "Organ wydający", "status" to "Status")
    "blood_donor" -> listOf("firstNames" to "Imię i nazwisko", "bloodDonorNumber" to "Numer legitymacji", "bloodDonorTitle" to "Stopień / tytuł", "bloodDonorLitres" to "Liczba oddanych litrów", "bloodDonorIssueDate" to "Data przyznania", "issuer" to "Organ wydający", "status" to "Status")
    "disability_card" -> listOf("firstNames" to "Imię i nazwisko", "disabilityCardNumber" to "Numer legitymacji", "disabilityCardIssueDate" to "Data wydania", "disabilityCardExpiry" to "Data ważności", "issuer" to "Organ wydający", "disabilityDecisionNumber" to "Numer orzeczenia", "disabilityDegree" to "Stopień", "status" to "Status")
    "vehicle_registration" -> listOf("vehicleRegistrationNumber" to "Numer rejestracyjny", "vehicleVin" to "VIN", "vehicleMakeModel" to "Marka i model", "vehicleDocumentNumber" to "Numer dowodu", "vehicleOwner" to "Właściciel", "vehicleFirstRegistration" to "Data pierwszej rejestracji", "issuer" to "Organ rejestrujący", "vehicleInspectionDue" to "Termin badania technicznego", "status" to "Status")
    "insurance_vehicle", "insurance_professional", "insurance_private", "insurance_business" -> listOf("insuranceProvider" to "Ubezpieczyciel", "insurancePolicyNumber" to "Numer polisy", "insuranceInsured" to "Ubezpieczony", "insuranceScope" to "Zakres ochrony", "insuranceStart" to "Okres ochrony od", "insuranceEnd" to "Okres ochrony do", "insuranceCoverageAmount" to "Suma gwarancyjna", "insuranceExclusions" to "Wyłączenia / uwagi", "insurancePremiumPaidDate" to "Data opłacenia składki", "entityName" to "Nazwa firmy / podmiotu", "entityNip" to "NIP", "insuranceStatus" to "Status")
    "criminal_record" -> listOf("firstNames" to "Imię i nazwisko", "pesel" to "PESEL", "criminalRecordNumber" to "Numer zaświadczenia", "criminalRecordIssueDate" to "Data wydania", "issuer" to "Organ wydający", "criminalRecordScope" to "Zakres informacji", "status" to "Status weryfikacji pliku")
    "mission_travel" -> listOf("missionOrganization" to "Organizacja", "missionBasis" to "Podstawa delegowania", "missionHolder" to "Delegowany", "missionRole" to "Funkcja / rola", "missionScope" to "Cel i zakres misji", "missionDestination" to "Państwo docelowe", "missionStart" to "Data rozpoczęcia", "missionEnd" to "Data zakończenia", "missionNumber" to "Numer decyzji", "missionInsurance" to "Ubezpieczenie i kontakt", "missionPermits" to "Wizy / zgody / akredytacje", "status" to "Status dokumentów")
    "ehic" -> listOf("firstNames" to "Imię i nazwisko", "ehicNumber" to "Numer karty", "pesel" to "Numer identyfikacyjny", "issuer" to "Instytucja wydająca", "ehicIssueDate" to "Data wydania", "ehicExpiry" to "Data ważności", "status" to "Status")
    "eu_education" -> listOf("firstNames" to "Imię i nazwisko", "professionalTitle" to "Kwalifikacja / zawód", "educationInstitution" to "Instytucja kształcąca", "educationLevel" to "Poziom kształcenia", "educationDiplomaNumber" to "Numer dyplomu", "issuer" to "Organ wydający", "educationLegalBasis" to "Podstawa prawna", "educationDestination" to "Państwo docelowe", "educationIssueDate" to "Data wydania", "educationCaseNumber" to "Numer sprawy", "educationScope" to "Zakres potwierdzenia", "status" to "Status")
    "signed_pdf", "imported" -> listOf(
        "documentTitle" to "Nazwa dokumentu", "documentNumber" to "Numer dokumentu",
        "documentIssuer" to "Wystawca", "documentDate" to "Data dokumentu"
    )
    else -> listOf(
        "firstNames" to "Imiona", "lastName" to "Nazwisko", "documentNumber" to "Numer dokumentu",
        "issueDate" to "Data wydania", "expiryDate" to "Termin ważności", "issuer" to "Wystawca"
    )
} + schemaFields).distinctBy { it.first }
}

internal fun credentialVisibleFields(
    fields: List<Triple<String, String, String>>,
    visibleFieldsConfigured: Boolean,
    visibleFieldKeys: Set<String>
): List<Triple<String, String, String>> =
    if (!visibleFieldsConfigured) fields else fields.filter { it.first in visibleFieldKeys }

internal const val CREDENTIAL_FIELD_HIDDEN = "NONE"
internal const val CREDENTIAL_FIELD_FRONT = "FRONT"
internal const val CREDENTIAL_FIELD_BACK = "BACK"

internal fun credentialFieldSide(
    key: String,
    visibleFieldsConfigured: Boolean,
    visibleFieldKeys: Set<String>,
    fieldSides: Map<String, String>
): String = fieldSides[key]?.takeIf { it in setOf(CREDENTIAL_FIELD_HIDDEN, CREDENTIAL_FIELD_FRONT, CREDENTIAL_FIELD_BACK) }
    ?: if (!visibleFieldsConfigured || key in visibleFieldKeys) CREDENTIAL_FIELD_FRONT else CREDENTIAL_FIELD_HIDDEN

internal fun splitCredentialFieldsForSides(
    fields: List<Triple<String, String, String>>,
    orientation: String,
    visibleFieldsConfigured: Boolean = false,
    visibleFieldKeys: Set<String> = emptySet(),
    fieldSides: Map<String, String> = emptyMap()
): Pair<List<Triple<String, String, String>>, List<Triple<String, String, String>>> {
    val front = fields.filter { (key, _, _) ->
        credentialFieldSide(key, visibleFieldsConfigured, visibleFieldKeys, fieldSides) == CREDENTIAL_FIELD_FRONT
    }
    val back = fields.filter { (key, _, _) ->
        credentialFieldSide(key, visibleFieldsConfigured, visibleFieldKeys, fieldSides) == CREDENTIAL_FIELD_BACK
    }
    return front to back
}

/** Calendar dates only; invalid or descriptive input must remain unclassified. */
internal fun parseCredentialExpiry(rawExpiry: String): java.time.LocalDate? {
    val value = rawExpiry.trim()
    if (value.isEmpty()) return null
    val polishLocale = java.util.Locale.forLanguageTag("pl-PL")
    val formats = listOf(
        java.time.format.DateTimeFormatter.ofPattern("d-M-uuuu"),
        java.time.format.DateTimeFormatter.ofPattern("d.M.uuuu"),
        java.time.format.DateTimeFormatter.ofPattern("d/M/uuuu"),
        java.time.format.DateTimeFormatter.ofPattern("d MMMM uuuu", polishLocale),
        java.time.format.DateTimeFormatter.ISO_LOCAL_DATE
    )
    return formats.firstNotNullOfOrNull { formatter ->
        runCatching {
            java.time.LocalDate.parse(value, formatter.withResolverStyle(java.time.format.ResolverStyle.STRICT))
        }.getOrNull()
    }?.takeIf { it.year in 1..9999 }
}

/** Legacy binary expiry filter: unknown text is not an explicit expiry. */
internal fun isCredentialValidByExpiry(rawExpiry: String): Boolean =
    parseCredentialExpiry(rawExpiry)?.let { !it.isBefore(java.time.LocalDate.now()) } ?: true

internal enum class CredentialExpiryState { UNKNOWN, EXPIRED, DUE_TODAY, DUE_WITHIN_90_DAYS, LATER }

internal fun credentialExpiryState(rawExpiry: String, today: java.time.LocalDate): CredentialExpiryState {
    val date = parseCredentialExpiry(rawExpiry) ?: return CredentialExpiryState.UNKNOWN
    val days = java.time.temporal.ChronoUnit.DAYS.between(today, date)
    return when {
        days < 0 -> CredentialExpiryState.EXPIRED
        days == 0L -> CredentialExpiryState.DUE_TODAY
        days <= 90 -> CredentialExpiryState.DUE_WITHIN_90_DAYS
        else -> CredentialExpiryState.LATER
    }
}

/** Resolves a document-specific status/expiry pair without treating missing data as proof of validity. */
internal fun credentialValidityForDocument(documentKey: String, values: Map<String, String>): Boolean? {
    val statusKeys = when (documentKey) {
        "identity" -> listOf("idStatus", "status")
        "passport" -> listOf("passportStatus", "status")
        "parliament" -> listOf("mpStatus", "status")
        "training" -> listOf("trainingStatus", "status")
        "student" -> listOf("studentStatus", "status")
        "disability" -> listOf("disabilityStatus", "status")
        "professional", "professional_medical", "professional_education", "professional_therapeutic", "professional_other" -> listOf("professionalStatus", "status")
        "church", "church_bishop", "church_archbishop", "church_cardinal", "church_abbot", "church_minister", "church_missionary" -> listOf("churchStatus", "status")
        "family", "organization_family" -> listOf("familyStatus", "status")
        "insurance_vehicle", "insurance_professional", "insurance_private", "insurance_business" -> listOf("insuranceStatus", "status")
        "mission_travel" -> listOf("missionStatus", "status")
        "ehic" -> listOf("ehicStatus", "status")
        "vaccines" -> listOf("vaccineStatus", "status")
        "loyalty", "loyalty_cards" -> listOf("loyaltyStatus", "status")
        "bank_accounts" -> listOf("accountStatus", "status")
        "children" -> listOf("childStatus", "status")
        "civil", "birth_extract", "marriage_extract", "death_extract" -> listOf("civilStatus", "status")
        "entity", "business", "registry", "organization_foundation", "organization_company", "organization_association" -> listOf("registryStatus", "entityStatus", "status")
        else -> listOf("status")
    }
    val expiryKeys = when (documentKey) {
        "identity" -> listOf("idExpiryDate", "expiryDate")
        "passport" -> listOf("passportExpiryDate", "expiryDate")
        "parliament" -> listOf("mpEnd", "expiryDate")
        "training" -> listOf("trainingValidUntil", "expiryDate")
        "student" -> listOf("studentValidity", "expiryDate")
        "disability" -> listOf("disabilityValidity", "expiryDate")
        "professional", "professional_medical", "professional_education", "professional_therapeutic", "professional_other" -> listOf("professionalValidity", "expiryDate")
        "church", "church_bishop", "church_archbishop", "church_cardinal", "church_abbot", "church_minister", "church_missionary" -> listOf("churchValidity", "expiryDate")
        "family", "organization_family" -> listOf("familyExpiryDate", "expiryDate")
        "large_family" -> listOf("largeFamilyExpiry", "expiryDate")
        "disability_card" -> listOf("disabilityCardExpiry", "expiryDate")
        "vehicle_registration" -> listOf("vehicleInspectionDue", "expiryDate")
        "insurance_vehicle", "insurance_professional", "insurance_private", "insurance_business" -> listOf("insuranceEnd", "expiryDate")
        "mission_travel" -> listOf("missionEnd", "expiryDate")
        "ehic" -> listOf("ehicExpiry", "expiryDate")
        "vaccines" -> listOf("vaccineExpiry", "expiryDate")
        "loyalty", "loyalty_cards" -> listOf("loyaltyExpiry", "expiryDate")
        "bank_accounts" -> listOf("accountExpiryDate", "expiryDate")
        "children" -> listOf("childDocumentExpiry", "expiryDate")
        "civil", "birth_extract", "marriage_extract", "death_extract" -> listOf("civilExpiryDate", "expiryDate")
        "entity", "business", "registry", "organization_foundation", "organization_company", "organization_association" -> listOf("registryExpiryDate", "entityExpiryDate", "expiryDate")
        else -> listOf("expiryDate", "validUntil", "documentExpiryDate")
    }
    val statuses = statusKeys.mapNotNull { key -> values[key]?.trim()?.takeIf { it.isNotEmpty() } }
        .map { it.lowercase(java.util.Locale.forLanguageTag("pl-PL")) }
    val expiries = expiryKeys.mapNotNull { key -> values[key]?.trim()?.takeIf { it.isNotEmpty() } }
    // Never use another document's fields from a shared profile as fallback.
    val invalidTokens = listOf(
        "nieważ", "unieważ", "utrac", "zwróc", "wygas", "zawies", "nieaktywn", "zablok", "zamknięt",
        "expired", "invalid", "revoked", "cancelled", "canceled", "inactive", "suspended"
    )
    if (statuses.any { status -> invalidTokens.any { status.contains(it) } }) return false
    val dates = expiries.mapNotNull(::parseCredentialExpiry)
    val today = java.time.LocalDate.now()
    if (dates.any { it.isBefore(today) }) return false
    val openEnded = setOf("bezterminowo", "bezterminowa", "bezterminowy", "do odwołania")
    // Malformed dates or conflicting local data cannot establish even local validity.
    if (expiries.any { parseCredentialExpiry(it) == null &&
            it.lowercase(java.util.Locale.forLanguageTag("pl-PL")) !in openEnded }) return null
    if (dates.distinct().size > 1) return null
    val activeStatuses = setOf("aktywny", "aktywna", "aktywne", "ważny", "ważna", "ważne", "active", "valid")
    if (statuses.any { it !in activeStatuses }) return null
    return if (dates.isNotEmpty() || statuses.isNotEmpty()) true else null
}

internal data class CredentialGraphicElement(
    val id: String,
    val assetId: String = "",
    val caption: String = "",
    val x: Float = 0f,
    val y: Float = 0f,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val captionScale: Float = 1f,
    val captionPosition: String = "Po prawej",
    val visible: Boolean = true,
    val tintColor: String = "",
    val captionAlignment: String = "Środek",
    val imageFilter: String = ""
)

internal fun defaultCredentialGraphicElements(settings: LegitimacyPreviewSettings): List<CredentialGraphicElement> =
    if (settings.graphicElementsConfigured || settings.graphicElements.isNotEmpty()) settings.graphicElements
    else listOf(
        CredentialGraphicElement("graphic-1", settings.flagAssetId, x = 0f, y = 0f,
            scale = 2f, rotation = settings.flagRotation, visible = settings.showFlag),
        CredentialGraphicElement("graphic-2", settings.crestAssetId,
            caption = settings.crestCaption.ifBlank { "Rzeczpospolita\nPolska" },
            x = 0f, y = 96f, scale = 2f, rotation = settings.crestRotation,
            captionScale = 1.5f, captionPosition = "Po prawej", visible = settings.showCrest)
    )

private fun encodeCredentialGraphicElements(elements: List<CredentialGraphicElement>): String =
    JSONArray().apply { elements.forEach { e ->
        put(JSONObject().put("id", e.id).put("assetId", e.assetId).put("caption", e.caption)
            .put("x", e.x).put("y", e.y).put("scale", e.scale).put("rotation", e.rotation)
            .put("captionScale", e.captionScale).put("captionPosition", e.captionPosition).put("visible", e.visible)
            .put("tintColor", e.tintColor).put("captionAlignment", e.captionAlignment).put("imageFilter", e.imageFilter))
    } }.toString()

private fun decodeCredentialGraphicElements(raw: String?): List<CredentialGraphicElement> = runCatching {
    val a = JSONArray(raw ?: "[]")
    (0 until a.length()).mapNotNull { i ->
        val e = a.optJSONObject(i) ?: return@mapNotNull null
        CredentialGraphicElement(e.optString("id", "graphic-" + (i + 1)), e.optString("assetId"), e.optString("caption"),
            e.optDouble("x", 0.0).toFloat().coerceIn(-180f, 360f),
            e.optDouble("y", 0.0).toFloat().coerceIn(-180f, 240f),
            e.optDouble("scale", 1.0).toFloat().coerceIn(0.25f, 6f),
            e.optDouble("rotation", 0.0).toFloat().coerceIn(-180f, 180f),
            e.optDouble("captionScale", 1.0).toFloat().coerceIn(0.5f, 4f),
            e.optString("captionPosition", "Po prawej"), e.optBoolean("visible", true),
            e.optString("tintColor", ""), e.optString("captionAlignment", "Środek"), e.optString("imageFilter", ""))
    }
}.getOrDefault(emptyList())
internal data class LegitimacyPreviewSettings(
    val showCard: Boolean = true,
    val showReverse: Boolean = false,
    val tileBackgroundAssetId: String = "",
    val tileVectorBackgroundAssetId: String = "",
    val showHologram: Boolean = false,
    val hologramAssetId: String = "builtin_drawable_file_00000000db3c820aa85356eab8c60f10",
    val hologramAlpha: Float = 0.46f,
    val hologramOffsetX: Float = 0f,
    val hologramOffsetY: Float = 0f,
    val hologramScale: Float = 1f,
    val tileIconAssetId: String = "",
    val tileVectorMotifId: String = "auto",
    val tileGradientPaletteId: String = "auto",

    val crestAssetId: String = "",
    val flagAssetId: String = "",
    val backgroundAssetId: String = "",
    val logoAssetId: String = "",
    val bumpMapAssetId: String = "",
    val bumpMapConfigured: Boolean = false,
    val bumpMapStrength: Float = 1.0f,
    val bumpMapBitDepth: Int = 8,
    val opticalMapsConfigured: Boolean = false,
    val photoBumpMapAssetId: String = "",
    val crestBumpMapAssetId: String = "",
    val logoBumpMapAssetId: String = "",
    val watermarkBumpMapAssetId: String = "",
    val hologramBumpMapAssetId: String = "",
    val photoBumpStrength: Float = 0.85f,
    val crestBumpStrength: Float = 1.1f,
    val logoBumpStrength: Float = 0.9f,
    val watermarkBumpStrength: Float = 0.55f,
    val hologramBumpStrength: Float = 1.25f,
    val opticalProfileId: String = "balanced",
    val opticalQuality: String = "auto",
    val graphicElements: List<CredentialGraphicElement> = emptyList(),
    val graphicElementsConfigured: Boolean = false,
    val crestCaption: String = "",
    val captionPosition: String = "Po prawej",
    val orientation: String = "PIONOWA",
    val visibleFields: Set<String> = emptySet(),
    val visibleFieldsConfigured: Boolean = false,
    val fieldSides: Map<String, String> = emptyMap(),
    val showPhoto: Boolean = true,
    val showFlag: Boolean = true,
    val showCrest: Boolean = true,
    val showLogo: Boolean = true,
    val showBackground: Boolean = true,
    val graphicScale: Float = 1f,
    val graphicRotation: Float = 0f,
    val graphicOffsetX: Float = 0f,
    val graphicOffsetY: Float = 0f,
    val crestScale: Float = 1f,
    val crestRotation: Float = 0f,
    val crestOffsetX: Float = 0f,
    val crestOffsetY: Float = 0f,
    val flagScale: Float = 1f,
    val flagRotation: Float = 0f,
    val flagOffsetX: Float = 0f,
    val flagOffsetY: Float = 0f,
    val labelScale: Float = 1f,
    val labelRotation: Float = 0f,
    val labelOffsetX: Float = 0f,
    val labelOffsetY: Float = 0f,
    val valueScale: Float = 1f,
    val valueRotation: Float = 0f,
    val valueOffsetX: Float = 0f,
    val valueOffsetY: Float = 0f,
    val fontFamily: String = "sans",
    val fontColor: String = "#FF000000",
    val imageFilter: String = "none",
    val individualAppearanceConfigured: Boolean = false,
    val photoImageFilter: String = "",
    val logoImageFilter: String = "none",
    val backgroundImageFilter: String = "none",
    val hologramImageFilter: String = "none"
)


internal val tileVectorMotifOptions = listOf(
    "auto" to "Automatyczny", "0" to "Heraldyczny znak", "1" to "Dokument",
    "2" to "Gmach / rejestr", "3" to "Krzyż", "4" to "Ród / rodzina",
    "5" to "Podróż / świat", "6" to "Edukacja", "7" to "Zdrowie"
)
internal data class TileGradientPalette(val id: String, val label: String, val colors: List<String>)
internal val tileGradientPaletteOptions = listOf(
    TileGradientPalette("auto", "Automatyczny", listOf("#FF0756A5", "#FF078FD0", "#FF42B9D8")),
    TileGradientPalette("azure", "Lazur", listOf("#FF003F87", "#FF1769AA", "#FF5AA6D1")),
    TileGradientPalette("gules", "Czerwień", listOf("#FF790018", "#FFB5122B", "#FFE36A72")),
    TileGradientPalette("sable", "Czerń", listOf("#FF171717", "#FF424242", "#FF777777")),
    TileGradientPalette("vert", "Zieleń", listOf("#FF064B35", "#FF167A50", "#FF71A878")),
    TileGradientPalette("purpure", "Purpura", listOf("#FF4A145F", "#FF762B83", "#FFB27BB5")),
    TileGradientPalette("or", "Złoto", listOf("#FF775000", "#FFB8860B", "#FFE8C66A")),
    TileGradientPalette("argent", "Srebro", listOf("#FF46515B", "#FF89949E", "#FFD5DCE2")),
    TileGradientPalette("murrey", "Morwa", listOf("#FF54133B", "#FF852653", "#FFC47791")),
    TileGradientPalette("tenne", "Tenne", listOf("#FF71330C", "#FFB65B1B", "#FFE1A15A")),
    TileGradientPalette("carnation", "Goździk", listOf("#FF9B315D", "#FFD45B83", "#FFF0A0B4")),
    TileGradientPalette("celeste", "Błękit", listOf("#FF176B83", "#FF3C9FB0", "#FF9AD5D4")),
    TileGradientPalette("copper", "Miedź", listOf("#FF663B2B", "#FF9D6248", "#FFD29A70")),
    TileGradientPalette("olive", "Oliwka", listOf("#FF4D4A16", "#FF85802A", "#FFC4B96B")),
    TileGradientPalette("indigo", "Indygo", listOf("#FF25205F", "#FF4D4696", "#FF9994D0")),
    TileGradientPalette("coral", "Koral", listOf("#FF8F342A", "#FFCE6250", "#FFF0A18A"))
)
private val tileIconChoices = listOf(
    "lib_ic_document" to "Dokument", "lib_ic_account" to "Osoba",
    "lib_ic_credit_card" to "Karta", "lib_ic_folder" to "Folder",
    "lib_ic_medical_record" to "Medyczny", "lib_ic_school" to "Edukacja",
    "lib_ic_building" to "Budynek", "lib_ic_wallet" to "Portfel",
    "lib_ic_fingerprint" to "Odcisk palca", "lib_ic_flag" to "Flaga",
    "tile_ic_student_outline" to "Uczeń / student",
    "tile_ic_disability_outline" to "Niepełnosprawność",
    "tile_ic_church_outline" to "Kościół", "tile_ic_civil_outline" to "Cywilny",
    "tile_ic_business_outline" to "Podmiot / firma",
    "mob_abroad" to "Usługi zagraniczne", "mob_cyber_safety" to "Cyberbezpieczeństwo",
    "mob_document_check" to "Weryfikacja dokumentu", "mob_environment" to "Środowisko",
    "mob_health" to "Zdrowie", "mob_payments" to "Płatności",
    "mob_penalties" to "Mandaty", "mob_pesel_check" to "Weryfikacja PESEL",
    "mob_pesel_lock" to "Zastrzeż PESEL", "mob_ticket" to "Bilety",
    "mob_transport" to "Transport",
    "service_folder" to "Folder usług", "service_pesel_check" to "Kontrola PESEL",
    "service_pesel_lock" to "Blokada PESEL", "service_prescription" to "Recepta",
    "service_profile" to "Profil", "service_ticket" to "Bilet"
)

internal const val GLOBAL_LEGITIMACY_APPEARANCE_KEY = "credential_template_global"

private const val BUILTIN_BACKGROUND_PREFIX = "builtin:"
private val builtInCredentialBackgrounds = listOf(
    "tlo_legitymacji_brazowe" to "Tło legitymacji — brązowe",
    "tlo_legitymacji_niebieskie" to "Tło legitymacji — niebieskie",
    "tlo_legitymacji_szare" to "Tło legitymacji — szare",
    "tlo_legitymacji_zielone" to "Tło legitymacji — zielone",
    "tlo_pionowe_oryginal" to "Tło pionowe — oryginalne",
    "tlo_poziome_oryginal" to "Tło poziome — oryginalne",
    "tlo_znak_wodny_pionowe" to "Znak wodny — pionowy",
    "tlo_znak_wodny_poziome" to "Znak wodny — poziomy",
    "file_000000000480820ab196baceb9149967" to "Wzór firmowy 01",
    "file_0000000009b8820abb055566e7a0d510" to "Wzór firmowy 02",
    "file_000000000fcc820a9f7e3c368750a9f5" to "Wzór firmowy 03",
    "file_00000000311c8246ad9be95179179050" to "Wzór firmowy 04",
    "file_0000000035e081f4a0a7990b576e5398" to "Wzór firmowy 05",
    "file_0000000041a881f4a930bd827168a8fa" to "Wzór firmowy 06",
    "file_00000000532082108d561dcd2385f8f9" to "Wzór firmowy 07",
    "file_000000005f44820abb5e05d54fcff000" to "Wzór firmowy 08",
    "file_0000000064c88210af96e02cb0511406" to "Wzór firmowy 09",
    "file_0000000068bc82108afd8c3f9a7876bf" to "Wzór firmowy 10",
    "file_0000000073d88210a0cf298c8b74878b" to "Wzór firmowy 11",
    "file_000000007db0820a9085e7c796d4701a" to "Wzór firmowy 12",
    "file_000000007f3c820a942cfb69396276d6" to "Wzór firmowy 13",
    "file_00000000818c8210b6fe5da7d5c5f9f1" to "Wzór firmowy 14",
    "file_000000008608820c90a96b72e9bb83ac" to "Wzór firmowy 15",
    "file_0000000088f0821083e4160489338d4d" to "Wzór firmowy 16",
    "file_0000000089ac81f690fed3eb6a132e54" to "Wzór firmowy 17",
    "file_0000000091148210832c52e04697ec21" to "Wzór firmowy 18",
    "file_00000000924c820abedccdc4a7f1d5be" to "Wzór firmowy 19",
    "file_0000000092f082109e9799ec12a74c01" to "Wzór firmowy 20",
    "file_000000009c9881f4815513656695564d" to "Wzór firmowy 21",
    "file_000000009d10820a995d6315d156b72e" to "Wzór firmowy 22",
    "file_00000000a704820a841a6bda2c3223cb" to "Wzór firmowy 23",
    "file_00000000b02082109be48ee61b0e7c96" to "Wzór firmowy 24",
    "file_00000000b0cc81f69235793665bc9eff" to "Wzór firmowy 25",
    "file_00000000c0f081f5990d08be15bbf139" to "Wzór firmowy 26",
    "file_00000000d43881f6b46d4ea66bdeb1fd" to "Wzór firmowy 27",
    "file_00000000d588820a9b141a8f2f8df7c5" to "Wzór firmowy 28",
    "file_00000000e0e4820a839fa3184993f41b" to "Wzór firmowy 29",
    "file_00000000e6d88210b265ef420ff089cd" to "Wzór firmowy 30",
    "file_00000000e8948210a70bd85e83a2e205" to "Wzór firmowy 31",
    "file_00000000e92482108cb3b56796451794" to "Wzór firmowy 32",
    "file_00000000f5b0820a9499b70ab02da04b" to "Wzór firmowy 33"
)

internal fun credentialBackgroundResourceId(context: Context, assetId: String): Int? {
    val resourceName = assetId.takeIf { it.startsWith(BUILTIN_BACKGROUND_PREFIX) }
        ?.removePrefix(BUILTIN_BACKGROUND_PREFIX) ?: return null
    return context.resources.getIdentifier(resourceName, "drawable", context.packageName)
        .takeIf { it != 0 }
}


internal fun mergeSharedLegitimacyAppearance(
    document: LegitimacyPreviewSettings,
    shared: LegitimacyPreviewSettings
): LegitimacyPreviewSettings {
    // Wspólny układ i geometria są nadrzędne dla każdej legitymacji.
    // Gdy skonfigurowano wspólny zestaw elementów graficznych, jego zasoby
    // zastępują zasoby dokumentu. Sam wspólny układ nie narusza identyfikacji
    // graficznej przypisanej do konkretnego dokumentu.
    val sharedGraphicsConfigured = shared.graphicElementsConfigured || shared.graphicElements.isNotEmpty()
    return document.copy(
        showReverse = shared.showReverse,
        orientation = shared.orientation,
        showPhoto = shared.showPhoto,
        showFlag = shared.showFlag,
        showCrest = shared.showCrest,
        showLogo = shared.showLogo,
        showBackground = shared.showBackground,
        crestAssetId = if (sharedGraphicsConfigured && shared.crestAssetId.isNotBlank()) shared.crestAssetId else document.crestAssetId.ifBlank { shared.crestAssetId },
        flagAssetId = if (sharedGraphicsConfigured && shared.flagAssetId.isNotBlank()) shared.flagAssetId else document.flagAssetId.ifBlank { shared.flagAssetId },
        backgroundAssetId = if (sharedGraphicsConfigured && shared.backgroundAssetId.isNotBlank()) shared.backgroundAssetId else document.backgroundAssetId.ifBlank { shared.backgroundAssetId },
        logoAssetId = if (sharedGraphicsConfigured && shared.logoAssetId.isNotBlank()) shared.logoAssetId else document.logoAssetId.ifBlank { shared.logoAssetId },
        graphicScale = shared.graphicScale,
        graphicRotation = shared.graphicRotation,
        graphicOffsetX = shared.graphicOffsetX,
        graphicOffsetY = shared.graphicOffsetY,
        crestScale = shared.crestScale,
        crestRotation = shared.crestRotation,
        crestOffsetX = shared.crestOffsetX,
        crestOffsetY = shared.crestOffsetY,
        flagScale = shared.flagScale,
        flagRotation = shared.flagRotation,
        flagOffsetX = shared.flagOffsetX,
        flagOffsetY = shared.flagOffsetY,
        labelScale = shared.labelScale,
        labelRotation = shared.labelRotation,
        labelOffsetX = shared.labelOffsetX,
        labelOffsetY = shared.labelOffsetY,
        valueScale = shared.valueScale,
        valueRotation = shared.valueRotation,
        valueOffsetX = shared.valueOffsetX,
        valueOffsetY = shared.valueOffsetY,
        fontFamily = shared.fontFamily,
        fontColor = document.fontColor.ifBlank { shared.fontColor },
        bumpMapAssetId = if (document.bumpMapConfigured) document.bumpMapAssetId else shared.bumpMapAssetId,
        bumpMapConfigured = document.bumpMapConfigured || shared.bumpMapConfigured,
        bumpMapStrength = if (document.bumpMapConfigured) document.bumpMapStrength else shared.bumpMapStrength,
        bumpMapBitDepth = shared.bumpMapBitDepth,
        photoBumpMapAssetId = if (document.opticalMapsConfigured) document.photoBumpMapAssetId else shared.photoBumpMapAssetId,
        crestBumpMapAssetId = if (document.opticalMapsConfigured) document.crestBumpMapAssetId else shared.crestBumpMapAssetId,
        logoBumpMapAssetId = if (document.opticalMapsConfigured) document.logoBumpMapAssetId else shared.logoBumpMapAssetId,
        watermarkBumpMapAssetId = if (document.opticalMapsConfigured) document.watermarkBumpMapAssetId else shared.watermarkBumpMapAssetId,
        hologramBumpMapAssetId = if (document.opticalMapsConfigured) document.hologramBumpMapAssetId else shared.hologramBumpMapAssetId,
        photoBumpStrength = if (document.opticalMapsConfigured) document.photoBumpStrength else shared.photoBumpStrength,
        crestBumpStrength = if (document.opticalMapsConfigured) document.crestBumpStrength else shared.crestBumpStrength,
        logoBumpStrength = if (document.opticalMapsConfigured) document.logoBumpStrength else shared.logoBumpStrength,
        watermarkBumpStrength = if (document.opticalMapsConfigured) document.watermarkBumpStrength else shared.watermarkBumpStrength,
        hologramBumpStrength = if (document.opticalMapsConfigured) document.hologramBumpStrength else shared.hologramBumpStrength,
        opticalProfileId = if (document.opticalMapsConfigured) document.opticalProfileId else shared.opticalProfileId,
        opticalQuality = if (document.opticalMapsConfigured) document.opticalQuality else shared.opticalQuality,
        opticalMapsConfigured = document.opticalMapsConfigured || shared.opticalMapsConfigured,
        imageFilter = shared.imageFilter,
        photoImageFilter = shared.photoImageFilter,
        logoImageFilter = shared.logoImageFilter,
        backgroundImageFilter = shared.backgroundImageFilter,
        hologramImageFilter = shared.hologramImageFilter,
        graphicElements = shared.graphicElements,
        graphicElementsConfigured = shared.graphicElementsConfigured
    )
}

internal object LegitimacyPreviewSettingsStore {
    private const val PREFS = "legitimacy_preview_preferences"

    fun load(context: Context, key: String): LegitimacyPreviewSettings {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val storedVisibleFields = p.getStringSet("${key}_visible_fields", emptySet())?.toSet().orEmpty()
        val storedFieldSides = p.getStringSet("${key}_field_sides", emptySet()).orEmpty().mapNotNull { entry ->
            val separator = entry.lastIndexOf("::")
            if (separator <= 0) null else entry.substring(0, separator) to entry.substring(separator + 2)
        }.toMap()
        return LegitimacyPreviewSettings(
            showCard = p.getBoolean("${key}_show_card", true),
            showReverse = p.getBoolean("${key}_show_reverse", false),
            tileBackgroundAssetId = p.getString("${key}_tile_background", "").orEmpty(),
            tileVectorBackgroundAssetId = p.getString("${key}_tile_vector_background", "").orEmpty(),
            showHologram = p.getBoolean("${key}_show_hologram", false),
            hologramAssetId = p.getString("${key}_hologram_asset", "builtin_drawable_file_00000000db3c820aa85356eab8c60f10").orEmpty(),
            hologramAlpha = p.getFloat("${key}_hologram_alpha", 0.46f),
            hologramOffsetX = p.getFloat("${key}_hologram_x", 0f),
            hologramOffsetY = p.getFloat("${key}_hologram_y", 0f),
            hologramScale = p.getFloat("${key}_hologram_scale", 1f),
            tileIconAssetId = p.getString("${key}_tile_icon", "").orEmpty(),
            tileVectorMotifId = p.getString("${key}_tile_vector_motif", "auto").orEmpty(),
            tileGradientPaletteId = p.getString("${key}_tile_gradient_palette", "auto").orEmpty(),
            crestAssetId = p.getString("${key}_crest", "").orEmpty(),
            flagAssetId = p.getString("${key}_flag", "").orEmpty(),
            backgroundAssetId = p.getString("${key}_background", "").orEmpty(),
            logoAssetId = p.getString("${key}_logo", "").orEmpty(),
            bumpMapAssetId = p.getString("${key}_bump_map_asset", "").orEmpty(),
            bumpMapConfigured = p.getBoolean("${key}_bump_map_configured", false),
            bumpMapStrength = p.getFloat("${key}_bump_map_strength", 1.0f).coerceIn(0f, 2.5f),
            bumpMapBitDepth = p.getInt("${key}_bump_map_bit_depth", 8).let { if (it in setOf(4, 6, 8)) it else 8 },
            opticalMapsConfigured = p.getBoolean("${key}_optical_maps_configured", false),
            photoBumpMapAssetId = p.getString("${key}_photo_bump_asset", "").orEmpty(),
            crestBumpMapAssetId = p.getString("${key}_crest_bump_asset", "").orEmpty(),
            logoBumpMapAssetId = p.getString("${key}_logo_bump_asset", "").orEmpty(),
            watermarkBumpMapAssetId = p.getString("${key}_watermark_bump_asset", "").orEmpty(),
            hologramBumpMapAssetId = p.getString("${key}_hologram_bump_asset", "").orEmpty(),
            photoBumpStrength = p.getFloat("${key}_photo_bump_strength", 0.85f).coerceIn(0f, 2.5f),
            crestBumpStrength = p.getFloat("${key}_crest_bump_strength", 1.1f).coerceIn(0f, 2.5f),
            logoBumpStrength = p.getFloat("${key}_logo_bump_strength", 0.9f).coerceIn(0f, 2.5f),
            watermarkBumpStrength = p.getFloat("${key}_watermark_bump_strength", 0.55f).coerceIn(0f, 2.5f),
            hologramBumpStrength = p.getFloat("${key}_hologram_bump_strength", 1.25f).coerceIn(0f, 2.5f),
            opticalProfileId = p.getString("${key}_optical_profile", "balanced").orEmpty(),
            opticalQuality = p.getString("${key}_optical_quality", "auto").orEmpty(),
            graphicElements = decodeCredentialGraphicElements(p.getString("${key}_graphic_elements", null)),
            graphicElementsConfigured = p.getBoolean("${key}_graphic_elements_configured", false),
            crestCaption = p.getString("${key}_caption", "").orEmpty(),
            captionPosition = p.getString("${key}_caption_position", "Po prawej").orEmpty(),
            orientation = p.getString("${key}_orientation", "PIONOWA").orEmpty(),
            visibleFields = storedVisibleFields,
            visibleFieldsConfigured = p.getBoolean("${key}_visible_fields_configured", storedVisibleFields.isNotEmpty()),
            fieldSides = storedFieldSides,
            showPhoto = p.getBoolean("${key}_show_photo", true),
            showFlag = p.getBoolean("${key}_show_flag", true),
            showCrest = p.getBoolean("${key}_show_crest", true),
            showLogo = p.getBoolean("${key}_show_logo", true),
            showBackground = p.getBoolean("${key}_show_background", true),
            graphicScale = p.getFloat("${key}_graphic_scale", 1f),
            graphicRotation = p.getFloat("${key}_graphic_rotation", 0f),
            graphicOffsetX = p.getFloat("${key}_graphic_x", 0f),
            graphicOffsetY = p.getFloat("${key}_graphic_y", 0f),
            crestScale = p.getFloat("${key}_crest_scale", p.getFloat("${key}_graphic_scale", 1f)),
            crestRotation = p.getFloat("${key}_crest_rotation", p.getFloat("${key}_graphic_rotation", 0f)),
            crestOffsetX = p.getFloat("${key}_crest_x", p.getFloat("${key}_graphic_x", 0f)),
            crestOffsetY = p.getFloat("${key}_crest_y", p.getFloat("${key}_graphic_y", 0f)),
            flagScale = p.getFloat("${key}_flag_scale", p.getFloat("${key}_graphic_scale", 1f)),
            flagRotation = p.getFloat("${key}_flag_rotation", p.getFloat("${key}_graphic_rotation", 0f)),
            flagOffsetX = p.getFloat("${key}_flag_x", 0f),
            flagOffsetY = p.getFloat("${key}_flag_y", 0f),
            labelScale = p.getFloat("${key}_label_scale", 1f),
            labelRotation = p.getFloat("${key}_label_rotation", 0f),
            labelOffsetX = p.getFloat("${key}_label_x", 0f),
            labelOffsetY = p.getFloat("${key}_label_y", 0f),
            valueScale = p.getFloat("${key}_value_scale", 1f),
            valueRotation = p.getFloat("${key}_value_rotation", 0f),
            valueOffsetX = p.getFloat("${key}_value_x", 0f),
            valueOffsetY = p.getFloat("${key}_value_y", 0f),
            fontFamily = p.getString("${key}_font_family", "sans").orEmpty(),
            fontColor = p.getString("${key}_font_color", if (key == GLOBAL_LEGITIMACY_APPEARANCE_KEY) "#FF000000" else "").orEmpty(),
            imageFilter = p.getString("${key}_image_filter", "none").orEmpty(),
            photoImageFilter = p.getString("${key}_photo_image_filter", "").orEmpty(),
            logoImageFilter = p.getString("${key}_logo_image_filter", "none").orEmpty(),
            backgroundImageFilter = p.getString("${key}_background_image_filter", "none").orEmpty(),
            hologramImageFilter = p.getString("${key}_hologram_image_filter", "none").orEmpty(),
            individualAppearanceConfigured = p.getBoolean("${key}_individual_appearance_configured", false)
        )
    }

    fun save(context: Context, key: String, value: LegitimacyPreviewSettings) {
        val editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        if (key == GLOBAL_LEGITIMACY_APPEARANCE_KEY) {
            // Jeden globalny zestaw parametrów geometrii i typografii wzoru.
            editor.putBoolean("${key}_show_card", value.showCard)
                .putBoolean("${key}_show_reverse", value.showReverse)
                .putString("${key}_tile_background", value.tileBackgroundAssetId)
                .putString("${key}_tile_vector_background", value.tileVectorBackgroundAssetId)
                .putString("global_document_tile_vector_background", value.tileVectorBackgroundAssetId)
                .putBoolean("${key}_show_hologram", value.showHologram)
                .putFloat("${key}_hologram_alpha", value.hologramAlpha)
                .putString("${key}_hologram_asset", value.hologramAssetId)
                .putFloat("${key}_hologram_x", value.hologramOffsetX)
                .putFloat("${key}_hologram_y", value.hologramOffsetY)
                .putFloat("${key}_hologram_scale", value.hologramScale)
                .putString("${key}_orientation", value.orientation)
                .putBoolean("${key}_show_photo", value.showPhoto)
                .putBoolean("${key}_show_flag", value.showFlag)
                .putBoolean("${key}_show_crest", value.showCrest)
                .putBoolean("${key}_show_logo", value.showLogo)
                .putBoolean("${key}_show_background", value.showBackground)
                .putFloat("${key}_graphic_scale", value.graphicScale)
                .putFloat("${key}_graphic_rotation", value.graphicRotation)
                .putFloat("${key}_graphic_x", value.graphicOffsetX)
                .putFloat("${key}_graphic_y", value.graphicOffsetY)
                .putFloat("${key}_crest_scale", value.crestScale)
                .putFloat("${key}_crest_rotation", value.crestRotation)
                .putFloat("${key}_crest_x", value.crestOffsetX)
                .putFloat("${key}_crest_y", value.crestOffsetY)
                .putFloat("${key}_flag_scale", value.flagScale)
                .putFloat("${key}_flag_rotation", value.flagRotation)
                .putFloat("${key}_flag_x", value.flagOffsetX)
                .putFloat("${key}_flag_y", value.flagOffsetY)
                .putFloat("${key}_label_scale", value.labelScale)
                .putFloat("${key}_label_rotation", value.labelRotation)
                .putFloat("${key}_label_x", value.labelOffsetX)
                .putFloat("${key}_label_y", value.labelOffsetY)
                .putFloat("${key}_value_scale", value.valueScale)
                .putFloat("${key}_value_rotation", value.valueRotation)
                .putFloat("${key}_value_x", value.valueOffsetX)
                .putFloat("${key}_value_y", value.valueOffsetY)
                .putString("${key}_font_family", value.fontFamily)
                .putString("${key}_font_color", value.fontColor)
                .putString("${key}_graphic_elements", encodeCredentialGraphicElements(value.graphicElements))
                .putString("${key}_bump_map_asset", value.bumpMapAssetId)
                .putBoolean("${key}_bump_map_configured", value.bumpMapConfigured)
                .putFloat("${key}_bump_map_strength", value.bumpMapStrength)
                .putInt("${key}_bump_map_bit_depth", value.bumpMapBitDepth)
                .putBoolean("${key}_optical_maps_configured", value.opticalMapsConfigured)
                .putString("${key}_photo_bump_asset", value.photoBumpMapAssetId)
                .putString("${key}_crest_bump_asset", value.crestBumpMapAssetId)
                .putString("${key}_logo_bump_asset", value.logoBumpMapAssetId)
                .putString("${key}_watermark_bump_asset", value.watermarkBumpMapAssetId)
                .putString("${key}_hologram_bump_asset", value.hologramBumpMapAssetId)
                .putFloat("${key}_photo_bump_strength", value.photoBumpStrength)
                .putFloat("${key}_crest_bump_strength", value.crestBumpStrength)
                .putFloat("${key}_logo_bump_strength", value.logoBumpStrength)
                .putFloat("${key}_watermark_bump_strength", value.watermarkBumpStrength)
                .putFloat("${key}_hologram_bump_strength", value.hologramBumpStrength)
                .putString("${key}_optical_profile", value.opticalProfileId)
                .putString("${key}_optical_quality", value.opticalQuality)
                .putBoolean("${key}_graphic_elements_configured", value.graphicElementsConfigured)
                .putString("${key}_image_filter", value.imageFilter)
                .putString("${key}_photo_image_filter", value.photoImageFilter)
                .putString("${key}_logo_image_filter", value.logoImageFilter)
                .putString("${key}_background_image_filter", value.backgroundImageFilter)
                .putString("${key}_hologram_image_filter", value.hologramImageFilter)
            listOf("crest", "flag", "background", "logo", "caption", "caption_position").forEach {
                editor.remove("${key}_$it")
            }
        } else {
            // W ustawieniach dokumentu zapisujemy wyłącznie przypisane mu zasoby.
            editor.putString("${key}_crest", value.crestAssetId)
                .putString("${key}_flag", value.flagAssetId)
                .putString("${key}_background", value.backgroundAssetId)
                .putString("${key}_tile_background", value.tileBackgroundAssetId)
                .putString("${key}_tile_vector_background", value.tileVectorBackgroundAssetId)
                .putBoolean("${key}_show_hologram", value.showHologram)
                .putFloat("${key}_hologram_alpha", value.hologramAlpha)
                .putString("${key}_hologram_asset", value.hologramAssetId)
                .putFloat("${key}_hologram_x", value.hologramOffsetX)
                .putFloat("${key}_hologram_y", value.hologramOffsetY)
                .putFloat("${key}_hologram_scale", value.hologramScale)
                .putString("${key}_tile_icon", value.tileIconAssetId)
                .putString("${key}_tile_vector_motif", value.tileVectorMotifId)
                .putString("${key}_tile_gradient_palette", value.tileGradientPaletteId)
                .putString("${key}_logo", value.logoAssetId)
                .putString("${key}_bump_map_asset", value.bumpMapAssetId)
                .putBoolean("${key}_bump_map_configured", value.bumpMapConfigured)
                .putFloat("${key}_bump_map_strength", value.bumpMapStrength)
                .putBoolean("${key}_optical_maps_configured", value.opticalMapsConfigured)
                .putString("${key}_photo_bump_asset", value.photoBumpMapAssetId)
                .putString("${key}_crest_bump_asset", value.crestBumpMapAssetId)
                .putString("${key}_logo_bump_asset", value.logoBumpMapAssetId)
                .putString("${key}_watermark_bump_asset", value.watermarkBumpMapAssetId)
                .putString("${key}_hologram_bump_asset", value.hologramBumpMapAssetId)
                .putFloat("${key}_photo_bump_strength", value.photoBumpStrength)
                .putFloat("${key}_crest_bump_strength", value.crestBumpStrength)
                .putFloat("${key}_logo_bump_strength", value.logoBumpStrength)
                .putFloat("${key}_watermark_bump_strength", value.watermarkBumpStrength)
                .putFloat("${key}_hologram_bump_strength", value.hologramBumpStrength)
                .putString("${key}_optical_profile", value.opticalProfileId)
                .putString("${key}_optical_quality", value.opticalQuality)
                .putString("${key}_graphic_elements", encodeCredentialGraphicElements(value.graphicElements))
                .putString("${key}_caption", value.crestCaption)
                .putString("${key}_caption_position", value.captionPosition)
                .putStringSet("${key}_visible_fields", value.visibleFields)
                .putBoolean("${key}_visible_fields_configured", value.visibleFieldsConfigured)
                .putStringSet("${key}_field_sides", value.fieldSides.map { (field, side) -> "${field}::${side}" }.toSet())
                .putString("${key}_font_color", value.fontColor)
                .putBoolean("${key}_individual_appearance_configured", value.individualAppearanceConfigured)
                .putBoolean("${key}_show_card", value.showCard)
                .putBoolean("${key}_show_reverse", value.showReverse)
                .putString("${key}_orientation", value.orientation)
                .putBoolean("${key}_show_photo", value.showPhoto)
                .putBoolean("${key}_show_flag", value.showFlag)
                .putBoolean("${key}_show_crest", value.showCrest)
                .putBoolean("${key}_show_logo", value.showLogo)
                .putBoolean("${key}_show_background", value.showBackground)
                .putFloat("${key}_graphic_scale", value.graphicScale)
                .putFloat("${key}_graphic_rotation", value.graphicRotation)
                .putFloat("${key}_graphic_x", value.graphicOffsetX)
                .putFloat("${key}_graphic_y", value.graphicOffsetY)
                .putFloat("${key}_crest_scale", value.crestScale)
                .putFloat("${key}_crest_rotation", value.crestRotation)
                .putFloat("${key}_crest_x", value.crestOffsetX)
                .putFloat("${key}_crest_y", value.crestOffsetY)
                .putFloat("${key}_flag_scale", value.flagScale)
                .putFloat("${key}_flag_rotation", value.flagRotation)
                .putFloat("${key}_flag_x", value.flagOffsetX)
                .putFloat("${key}_flag_y", value.flagOffsetY)
                .putFloat("${key}_label_scale", value.labelScale)
                .putFloat("${key}_label_rotation", value.labelRotation)
                .putFloat("${key}_label_x", value.labelOffsetX)
                .putFloat("${key}_label_y", value.labelOffsetY)
                .putFloat("${key}_value_scale", value.valueScale)
                .putFloat("${key}_value_rotation", value.valueRotation)
                .putFloat("${key}_value_x", value.valueOffsetX)
                .putFloat("${key}_value_y", value.valueOffsetY)
                .putString("${key}_font_family", value.fontFamily)
                .putString("${key}_image_filter", value.imageFilter)
                .putString("${key}_photo_image_filter", value.photoImageFilter)
                .putString("${key}_logo_image_filter", value.logoImageFilter)
                .putString("${key}_background_image_filter", value.backgroundImageFilter)
                .putString("${key}_hologram_image_filter", value.hologramImageFilter)
            // Parametry wzoru indywidualnego są zapisywane powyżej i nie mogą być usuwane.
            if (value.tileVectorBackgroundAssetId.isBlank()) {
                editor.remove("${key}_tile_vector_background")
            } else {
                editor.putString("${key}_tile_vector_background", value.tileVectorBackgroundAssetId)
            }
        }
        check(editor.commit()) { "Nie udało się zapisać ustawień wyglądu legitymacji." }
    }

    /** Serializes every per-document layout preference into the vCard archive. */
    fun exportAll(context: Context): Map<String, String> {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return preferences.all.mapNotNull { (key, value) ->
            val encoded = when (value) {
                is Boolean -> "b:" + value.toString()
                is String -> "s:" + value
                is Set<*> -> "a:" + org.json.JSONArray(value.filterIsInstance<String>()).toString()
                else -> null
            }
            encoded?.let { "cs_$key" to it }
        }.toMap()
    }

    /** Restores only recognized credential-setting values; unrelated profile fields are untouched. */
    fun importAll(context: Context, values: Map<String, String>) {
        val editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        values.filterKeys { it.startsWith("cs_") }.forEach { (archiveKey, encoded) ->
            val key = archiveKey.removePrefix("cs_")
            require(key.matches(Regex("[A-Za-z0-9_-]{1,96}"))) { "Nieprawidłowy klucz ustawienia legitymacji." }
            when {
                encoded.startsWith("b:") -> editor.putBoolean(key, encoded.removePrefix("b:").toBooleanStrict())
                encoded.startsWith("s:") -> editor.putString(key, encoded.removePrefix("s:"))
                encoded.startsWith("a:") -> {
                    val json = org.json.JSONArray(encoded.removePrefix("a:"))
                    editor.putStringSet(key, (0 until json.length()).map { json.getString(it) }.toSet())
                }
                else -> error("Nieobsługiwany format ustawienia legitymacji: $key")
            }
        }
        check(editor.commit()) { "Nie udało się przywrócić ustawień legitymacji." }
    }
}

@Composable
internal fun rememberLegitimacyPreviewSettings(documentKey: String): MutableState<LegitimacyPreviewSettings> {
    val context = LocalContext.current
    val state = remember(documentKey) {
        mutableStateOf(
            if (documentKey == GLOBAL_LEGITIMACY_APPEARANCE_KEY) {
                LegitimacyPreviewSettingsStore.load(context, documentKey)
            } else {
                mergeSharedLegitimacyAppearance(
                    LegitimacyPreviewSettingsStore.load(context, documentKey),
                    LegitimacyPreviewSettingsStore.load(context, GLOBAL_LEGITIMACY_APPEARANCE_KEY)
                )
            }
        )
    }
    return state
}


@Composable
private fun OpticalMapEditor(
    title: String,
    selectedId: String,
    strength: Float,
    choices: List<Triple<String, String, Bitmap?>>,
    onChange: (String, Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text("$title — mapa wysokości / normalnych", fontWeight = FontWeight.Medium)
        GraphicAssetPreviewGrid(title = "Źródło SVG", selectedId = selectedId, choices = choices, onSelect = { onChange(it, strength) })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Relief " + "%.2f".format(strength), modifier = Modifier.weight(1f))
            TextButton(onClick = { onChange("", 0f) }) { Text("Wyłącz") }
            TextButton(onClick = { onChange(selectedId, 1f) }) { Text("Reset") }
        }
        Slider(value = strength, onValueChange = { onChange(selectedId, it) }, valueRange = 0f..2.5f)
    }
}
@Composable
private fun GraphicAssetPreviewGrid(
    title: String,
    selectedId: String,
    choices: List<Triple<String, String, Bitmap?>>,
    onSelect: (String) -> Unit
) {
    val expanded = androidx.compose.runtime.saveable.rememberSaveable(title) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().clickable { expanded.value = !expanded.value }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(if (expanded.value) "−" else "+")
        }
        if (expanded.value) choices.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { (id, label, bitmap) ->
                    Card(
                        modifier = Modifier.weight(1f).clickable { onSelect(id) },
                        border = androidx.compose.foundation.BorderStroke(
                            if (id == selectedId) 2.dp else 1.dp,
                            if (id == selectedId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (bitmap != null) {
                                Image(bitmap.asImageBitmap(), contentDescription = label,
                                    modifier = Modifier.fillMaxWidth().height(120.dp).background(MaterialTheme.colorScheme.surfaceVariant), contentScale = ContentScale.Fit)
                            } else {
                                Box(Modifier.fillMaxWidth().height(120.dp).background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center) {
                                    Text("Domyślne", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 2)
                            if (id == selectedId) Text("Wybrano", color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private fun previewThumbnail(context: Context, assetId: String): Bitmap? {
    val bitmap = if (assetId.startsWith(BUILTIN_BACKGROUND_PREFIX)) {
        val resourceName = assetId.removePrefix(BUILTIN_BACKGROUND_PREFIX)
        val resourceId = context.resources.getIdentifier(resourceName, "drawable", context.packageName)
        resourceId.takeIf { it != 0 }?.let {
            BitmapFactory.decodeResource(context.resources, it, BitmapFactory.Options().apply { inSampleSize = 8 })
        }
    } else DocumentBrandStore.preview(context, assetId)
    bitmap ?: return null
    val maxEdge = 360
    if (bitmap.width <= maxEdge && bitmap.height <= maxEdge) return bitmap
    val scale = maxEdge.toFloat() / maxOf(bitmap.width, bitmap.height)
    val thumbnail = Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1),
        (bitmap.height * scale).toInt().coerceAtLeast(1), true)
    if (thumbnail !== bitmap) bitmap.recycle()
    return thumbnail
}
/** Descriptive, topic-specific icons for expandable settings tiles. */
internal fun settingsSectionPresentation(title: String): Pair<Int, String> = when (title) {
    "Rozmowy i historia" -> R.drawable.lib_ic_clock to "Zapisane rozmowy i projekty"
    "Tryb pracy" -> R.drawable.lib_ic_settings to "Wybór lokalnego lub zewnętrznego asystenta"
    "Instalacja i aktywacja modeli" -> R.drawable.lib_ic_download to "Zweryfikowany katalog i instalacje"
    "Wyszukiwanie modeli" -> R.drawable.lib_ic_search to "Modele według możliwości urządzenia"
    "Modele Qwen • GGUF" -> R.drawable.lib_ic_database to "Warianty lokalnych modeli językowych"
    "Komunikacja i integracje" -> R.drawable.lib_ic_cloud to "Asystent, poczta, serwery i języki"
    "Bezpieczeństwo" -> R.drawable.lib_ic_shield to "Hasło i PIN aplikacji"
    "Wygląd aplikacji" -> R.drawable.lib_ic_image to "Motywy, widoczność, układ i wzory"
    "Narzędzia" -> R.drawable.lib_ic_folder to "Edycja danych, pliki i katalog dokumentów"
    "Kopie zapasowe i przenoszenie danych" -> R.drawable.lib_ic_sync to "Odzyskiwanie, import i eksport"
    "Finanse" -> R.drawable.lib_ic_wallet to "Rachunki płatnicze i ewidencje"
    "Wygląd kafelków w oknie Dokumenty" -> R.drawable.lib_ic_image to "Rozmiar i układ kafelków"
    "Odczyt dokumentu przez OCR" -> R.drawable.lib_ic_camera to "Zdjęcia, PDF, rozpoznany tekst i propozycje pól"
    "Źródło dokumentu" -> R.drawable.lib_ic_upload to "Pochodzenie i załączniki"
    "Dane osoby i dokumentu" -> R.drawable.lib_ic_account to "Pola informacyjne"
    "Ustalony stopień i okres" -> R.drawable.lib_ic_calendar to "Zakres i daty"
    "Wskazania i potrzeby wsparcia" -> R.drawable.lib_ic_support to "Informacje o potrzebach"
    "Metodologia i ocena funkcjonalna (opcjonalnie)" -> R.drawable.lib_ic_accessibility to "Opcjonalne informacje o ocenie"
    "Miejsce wyświetlania każdego pola", "Warstwy i rozmieszczenie grafik", "Orientacja i widoczność" -> R.drawable.lib_ic_sort to "Rozmieszczenie i układ"
    "Fotografia dokumentu", "Fotografia posiadacza" -> R.drawable.lib_ic_camera to "Opcje fotografii"
    "Kolor czcionki", "Paleta kolorów kafelków" -> R.drawable.lib_ic_edit to "Ustawienia kolorystyczne"
    "Widoczność legitymacji", "Widoczność elementów graficznych" -> R.drawable.lib_ic_visibility to "Widoczne elementy"
    "Podgląd dokumentu", "Podgląd legitymacji" -> R.drawable.lib_ic_search to "Sprawdź bieżący podgląd"
    "Przywracanie ustawień" -> R.drawable.lib_ic_refresh to "Powrót do wartości domyślnych"
    else -> R.drawable.lib_ic_settings to "Ustawienia tej sekcji"
}

/** Settings tile, initially collapsed; contents are composed only on expansion. */
@Composable
internal fun CollapsibleGraphicSettingsSection(title: String, content: @Composable () -> Unit) {
    var expanded by remember(title) { mutableStateOf(false) }
    MoreTileSurface {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .semantics { stateDescription = if (expanded) "Rozwinięta" else "Zwinięta" }
                .clickable(role = Role.Button) { expanded = !expanded }
                .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically) {
                val (icon, description) = settingsSectionPresentation(title)
                androidx.compose.material3.Icon(
                    painterResource(icon), contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                    Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall)
                }
                Text(if (expanded) "Zwiń ⌃" else "Rozwiń ⌄", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
            if (expanded) Column(Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
        }
    }
}

@Composable
internal fun LegitimacyPreviewSettingsPanel(
    documentKey: String,
    settings: LegitimacyPreviewSettings,
    onChange: (LegitimacyPreviewSettings) -> Unit,
    assetRevision: Int = 0,
    assetSelectionOnly: Boolean = false,
    showCredentialPreview: Boolean = true
) {
    val context = LocalContext.current
    var individualFontColor by remember(documentKey) { mutableStateOf(LegitimacyPreviewSettingsStore.load(context, documentKey).fontColor) }
    var assets by remember(documentKey) { mutableStateOf(DocumentBrandStore.list(context)) }
    var crestMenu by remember { mutableStateOf(false) }
    var flagMenu by remember { mutableStateOf(false) }
    var backgroundMenu by remember { mutableStateOf(false) }
    var logoMenu by remember { mutableStateOf(false) }
    var positionMenu by remember { mutableStateOf(false) }
    var importKind by remember { mutableStateOf("Herb") }
    var selectedGraphicSlot by remember { mutableStateOf("graphic-1") }
    var expandedGraphicId by remember(documentKey) { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("") }

    fun update(value: LegitimacyPreviewSettings) {
        val withGraphicList = if (!assetSelectionOnly && documentKey == GLOBAL_LEGITIMACY_APPEARANCE_KEY &&
            value.graphicElements != settings.graphicElements) value.copy(graphicElementsConfigured = true) else value
        val persisted = if (assetSelectionOnly) withGraphicList.copy(fontColor = individualFontColor)
            else if (documentKey != GLOBAL_LEGITIMACY_APPEARANCE_KEY) withGraphicList.copy(individualAppearanceConfigured = true)
            else withGraphicList
        LegitimacyPreviewSettingsStore.save(context, documentKey, persisted)
        val effective = if (assetSelectionOnly && individualFontColor.isBlank()) {
            value.copy(fontColor = LegitimacyPreviewSettingsStore.load(context, GLOBAL_LEGITIMACY_APPEARANCE_KEY).fontColor)
        } else if (assetSelectionOnly) value.copy(fontColor = individualFontColor) else persisted
        onChange(effective)
    }

    fun updateFontColor(color: String) {
        if (assetSelectionOnly) individualFontColor = color
        update(settings.copy(fontColor = color))
    }

    fun selectOrientation(target: String) {
        update(settings.copy(orientation = target))
    }

    val crestPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            DocumentBrandStore.import(context, uri, "legitimacy:$documentKey", "Herb", "Herb legitymacji")
        }.onSuccess {
            assets = DocumentBrandStore.list(context)
            val imported = assets.lastOrNull { it.owner == "legitimacy:$documentKey" && it.kind == "Herb" }
            if (imported != null) update(settings.copy(crestAssetId = imported.id))
            message = "Wczytano herb. Ustawienie zapisano."
        }.onFailure { message = "Nie udało się wczytać herbu: ${it.message ?: "błąd"}" }
    }
    val flagPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            DocumentBrandStore.import(context, uri, "legitimacy:$documentKey", "Flaga", "Flaga legitymacji")
        }.onSuccess {
            assets = DocumentBrandStore.list(context)
            val imported = assets.lastOrNull { it.owner == "legitimacy:$documentKey" && it.kind == "Flaga" }
            if (imported != null) update(settings.copy(flagAssetId = imported.id))
            message = "Wczytano flagę. Ustawienie zapisano."
        }.onFailure { message = "Nie udało się wczytać flagi: ${it.message ?: "błąd"}" }
    }

    val genericGraphicPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            DocumentBrandStore.import(context, uri, "legitimacy:$documentKey", "Logo", "Element graficzny legitymacji")
        }.onSuccess {
            assets = DocumentBrandStore.list(context)
            val imported = assets.lastOrNull { it.owner == "legitimacy:$documentKey" && it.kind == "Logo" }
            if (imported != null) {
                val current = defaultCredentialGraphicElements(settings).toMutableList()
                val index = current.indexOfFirst { it.id == selectedGraphicSlot }.takeIf { it >= 0 } ?: 0
                current[index] = current[index].copy(assetId = imported.id)
                update(settings.copy(graphicElements = current))
            }
            message = "Dodano grafikę do wybranego elementu."
        }.onFailure { message = "Nie udało się wczytać grafiki: ${it.message ?: "błąd"}" }
    }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->        if (uri != null) runCatching {
            DocumentBrandStore.import(context, uri, "legitimacy:${documentKey}", "Logo", "Logo wystawcy")
        }.onSuccess {
            assets = DocumentBrandStore.list(context)
            val imported = assets.lastOrNull { it.owner == "legitimacy:${documentKey}" && it.kind == "Logo" }
            if (imported != null) update(settings.copy(logoAssetId = imported.id))
            message = "Wczytano logo. Ustawienie zapisano."
        }.onFailure { message = "Nie udało się wczytać logo." }
    }

    val backgroundPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            DocumentBrandStore.import(context, uri, "legitimacy:$documentKey", "Tło dokumentu", "Tło legitymacji")
        }.onSuccess {
            assets = DocumentBrandStore.list(context)
            val imported = assets.lastOrNull { it.owner == "legitimacy:$documentKey" && it.kind == "Tło dokumentu" }
            if (imported != null) update(settings.copy(backgroundAssetId = imported.id))
            message = "Wczytano tło legitymacji. Ustawienie zapisano."
        }.onFailure { message = "Nie udało się wczytać tła: ${it.message ?: "błąd"}" }
    }

    val tileBackgroundPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            DocumentBrandStore.import(context, uri, "legitimacy:$documentKey", "Tło kafelka", "Tło kafelka dokumentu")
        }.onSuccess {
            assets = DocumentBrandStore.list(context)
            val imported = assets.lastOrNull { it.owner == "legitimacy:$documentKey" && it.kind == "Tło kafelka" }
            if (imported != null) update(settings.copy(tileBackgroundAssetId = imported.id))
            message = "Wczytano tło kafelka. Ustawienie zapisano."
        }.onFailure { message = "Nie udało się wczytać tła kafelka: ${it.message ?: "błąd"}" }
    }

    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                when {
                    assetSelectionOnly -> "Grafiki przypisane do tego dokumentu"
                    documentKey == GLOBAL_LEGITIMACY_APPEARANCE_KEY -> "Wspólny wygląd wszystkich legitymacji"
                    else -> "Indywidualny wygląd legitymacji"
                },
                fontWeight = FontWeight.Bold
            )
            if (assetSelectionOnly) {
                CollapsibleGraphicSettingsSection("Widoczność legitymacji") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = settings.showCard, onCheckedChange = { update(settings.copy(showCard = it)) })
                    Text("Wyświetlaj tę legitymację")
                }
                }
            }
            if (!assetSelectionOnly) {
            CollapsibleGraphicSettingsSection("Orientacja i widoczność") {
            Text("Orientacja", fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = settings.orientation == "PIONOWA", onClick = { selectOrientation("PIONOWA") })
                Text("Pionowa")
                Spacer(Modifier.width(12.dp))
                RadioButton(selected = settings.orientation == "POZIOMA", onClick = { selectOrientation("POZIOMA") })
                Text("Pozioma")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = settings.showCard, onCheckedChange = { update(settings.copy(showCard = it)) })
                Text("Wyświetlaj całą legitymację w podglądzie")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = settings.showReverse, onCheckedChange = { update(settings.copy(showReverse = it)) })
                Text("Wyświetlaj rewers (domyślnie ukryty)")
            }
            }
            CollapsibleGraphicSettingsSection("Kolor czcionki") {
            Text(if (assetSelectionOnly) "Indywidualny kolor czcionki" else "Domyślny kolor czcionki wszystkich legitymacji", fontWeight = FontWeight.SemiBold)
            if (assetSelectionOnly) {
                FilterChip(selected = individualFontColor.isBlank(), onClick = { updateFontColor("") }, label = { Text("Kolor wspólny") })
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "#FF000000" to "Czarny", "#FF263238" to "Grafit", "#FF17365D" to "Granat",
                    "#FF174A35" to "Zieleń", "#FF7A1F2B" to "Bordo", "#FF6B4423" to "Brąz",
                    "#FF1565C0" to "Niebieski", "#FF5E35B1" to "Fiolet"
                ).forEach { (hex, label) ->
                    val selectedColor = if (assetSelectionOnly) individualFontColor else settings.fontColor
                    FilterChip(selected = selectedColor.equals(hex, true), onClick = { updateFontColor(hex) }, label = { Text(label) })
                }
            }
            Text("Kolor wspólny jest domyślnie czarny. W ustawieniach dokumentu możesz wybrać kolor indywidualny albo wrócić do koloru wspólnego.", style = MaterialTheme.typography.bodySmall)
            }
            CollapsibleGraphicSettingsSection("Widoczność elementów graficznych") {
            Text("Elementy graficzne", fontWeight = FontWeight.SemiBold)
            listOf(
                Triple(settings.showPhoto, "Fotografia", { v: Boolean -> update(settings.copy(showPhoto = v)) }),
                Triple(settings.showLogo, "Logo wystawcy", { v: Boolean -> update(settings.copy(showLogo = v)) }),
                Triple(settings.showBackground, "Tło dokumentu", { v: Boolean -> update(settings.copy(showBackground = v)) })
            ).forEach { (checked, label, onToggle) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = checked, onCheckedChange = onToggle)
                    Text(label, style = MaterialTheme.typography.bodyMedium)
                }
            }
            }
            CollapsibleGraphicSettingsSection("Relief i efekty optyczne 3D") {
            Text("Mapa wypukłości SVG", fontWeight = FontWeight.SemiBold)
            Text(
                "Wybierz grafikę wektorową używaną jako źródło reliefu. Kształty i przezroczystość SVG zostaną zrasteryzowane do mapy wysokości. Możesz wskazać logo, godło, znak wodny albo hologram przypisany do tej legitymacji.",
                style = MaterialTheme.typography.bodySmall
            )
            GraphicAssetPreviewGrid(
                title = "Źródło mapy wypukłości",
                selectedId = settings.bumpMapAssetId,
                choices = remember(documentKey, assets) {
                    listOf(Triple("", "Automatycznie — tło dokumentu", null)) +
                        assets.filter { asset ->
                            (asset.file.endsWith(".svg", true) || asset.file.endsWith(".svg.enc", true)) ||
                                asset.mimeType.equals("image/svg+xml", true) ||
                                (asset.file.startsWith("resource:") && asset.kind in setOf(
                                    "Ikona wektorowa", "Ikona wektorowa kafelka",
                                    "Tło wektorowe", "Grafika wektorowa tła kafelków"
                                ))
                        }.distinctBy { it.id }.map { Triple(it.id, it.label, previewThumbnail(context, it.id)) }
                },
                onSelect = { selected -> update(settings.copy(bumpMapAssetId = selected, bumpMapConfigured = true)) }
            )
            Text("Siła reliefu: ${"%.2f".format(settings.bumpMapStrength)}")
            Slider(
                value = settings.bumpMapStrength,
                onValueChange = { strength -> update(settings.copy(bumpMapStrength = strength)) },
                valueRange = 0f..2.5f
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.bumpMapAssetId.isBlank(),
                    onClick = { update(settings.copy(bumpMapAssetId = "", bumpMapConfigured = true)) },
                    label = { Text("Tło") }
                )
                FilterChip(
                    selected = settings.bumpMapStrength == 1f,
                    onClick = { update(settings.copy(bumpMapStrength = 1f)) },
                    label = { Text("Domyślna siła") }
                )
                FilterChip(
                    selected = settings.bumpMapStrength == 0f,
                    onClick = { update(settings.copy(bumpMapStrength = 0f)) },
                    label = { Text("Wyłącz relief") }
                )
            }
            Text("Wielowarstwowy model optyczny", fontWeight = FontWeight.SemiBold)
            Text("Każda powierzchnia ma własną mapę wysokości, mapę normalnych wyliczaną z grafiki i siłę połysku. Efekty są dekoracyjne i nie stanowią zabezpieczeń urzędowych.", style = MaterialTheme.typography.bodySmall)
            Text("Precyzja mapy reliefu", fontWeight = FontWeight.Medium)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(8 to "8-bit / 256 poziomów", 6 to "6-bit / 64 poziomy", 4 to "4-bit / 16 poziomów").forEach { (bits, label) ->
                    FilterChip(selected = settings.bumpMapBitDepth == bits,
                        onClick = { update(settings.copy(bumpMapBitDepth = bits, bumpMapConfigured = true)) },
                        label = { Text(label) })
                }
            }
            Text("Profil optyczny", fontWeight = FontWeight.Medium)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("matte" to "Matowy", "balanced" to "Zrównoważony", "glossy" to "Błyszczący", "holographic" to "Iryzujący").forEach { (id, label) ->
                    FilterChip(selected = settings.opticalProfileId == id, onClick = { update(settings.copy(opticalProfileId = id, opticalMapsConfigured = true)) }, label = { Text(label) })
                }
            }
            Text("Jakość animacji", fontWeight = FontWeight.Medium)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("auto" to "Automatyczna", "performance" to "Wydajność", "balanced" to "Średnia", "quality" to "Wysoka").forEach { (id, label) ->
                    FilterChip(selected = settings.opticalQuality == id, onClick = { update(settings.copy(opticalQuality = id, opticalMapsConfigured = true)) }, label = { Text(label) })
                }
            }
            val opticalChoices = remember(documentKey, assets) {
                listOf(Triple("", "Automatycznie — grafika elementu", null)) + assets.filter { asset ->
                    asset.mimeType.startsWith("image/", true) ||
                        asset.file.endsWith(".svg", true) || asset.file.endsWith(".svg.enc", true) ||
                        (asset.file.startsWith("resource:") && asset.kind in setOf(
                            "Ikona wektorowa", "Ikona wektorowa kafelka", "Tło wektorowe",
                            "Grafika wektorowa tła kafelków", "Herb", "Godło", "Logo", "Flaga",
                            "Fotografia", "Znak wodny", "Tło dokumentu", "Pieczęć"
                        ))
                }.distinctBy { it.id }.map { Triple(it.id, it.label, previewThumbnail(context, it.id)) }
            }
            OpticalMapEditor("Fotografia", settings.photoBumpMapAssetId, settings.photoBumpStrength, opticalChoices) { id, value -> update(settings.copy(photoBumpMapAssetId = id, photoBumpStrength = value, opticalMapsConfigured = true)) }
            OpticalMapEditor("Godło / herb", settings.crestBumpMapAssetId, settings.crestBumpStrength, opticalChoices) { id, value -> update(settings.copy(crestBumpMapAssetId = id, crestBumpStrength = value, opticalMapsConfigured = true)) }
            OpticalMapEditor("Logo", settings.logoBumpMapAssetId, settings.logoBumpStrength, opticalChoices) { id, value -> update(settings.copy(logoBumpMapAssetId = id, logoBumpStrength = value, opticalMapsConfigured = true)) }
            OpticalMapEditor("Znaki wodne", settings.watermarkBumpMapAssetId, settings.watermarkBumpStrength, opticalChoices) { id, value -> update(settings.copy(watermarkBumpMapAssetId = id, watermarkBumpStrength = value, opticalMapsConfigured = true)) }
            OpticalMapEditor("Hologram", settings.hologramBumpMapAssetId, settings.hologramBumpStrength, opticalChoices) { id, value -> update(settings.copy(hologramBumpMapAssetId = id, hologramBumpStrength = value, opticalMapsConfigured = true)) }
            }
            CollapsibleGraphicSettingsSection("Warstwy i rozmieszczenie grafik") {
            Text("Elementy graficzne legitymacji", fontWeight = FontWeight.SemiBold)
            Text("Możesz dodawać dowolną liczbę niezależnych elementów. Każdy może mieć własną grafikę, kolor, położenie, skalę, obrót i opcjonalny podpis.", style = MaterialTheme.typography.bodySmall)
            CollapsibleGraphicSettingsSection("Fotografia posiadacza") {
                CredentialImageFilterPicker(effectivePhotoImageFilter(settings)) {
                    update(settings.copy(photoImageFilter = it))
                }
            }
            val editableGraphics = defaultCredentialGraphicElements(settings)
            editableGraphics.forEachIndexed { index, element ->
                MoreTileSurface {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(when (element.id) {
                                "graphic-1" -> "Flaga"
                                "graphic-2" -> "Godło / herb"
                                else -> "Element ${index + 1}"
                            }, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                            TextButton(onClick = {
                                if (index > 0) update(settings.copy(graphicElements = editableGraphics.toMutableList().apply {
                                    add(index - 1, removeAt(index))
                                }))
                            }, enabled = index > 0) { Text("↑") }
                            TextButton(onClick = {
                                if (index < editableGraphics.lastIndex) update(settings.copy(graphicElements = editableGraphics.toMutableList().apply {
                                    add(index + 1, removeAt(index))
                                }))
                            }, enabled = index < editableGraphics.lastIndex) { Text("↓") }
                            TextButton(onClick = {
                                expandedGraphicId = if (expandedGraphicId == element.id) null else element.id
                            }) { Text(if (expandedGraphicId == element.id) "Zwiń" else "Rozwiń") }
                            Checkbox(checked = element.visible, onCheckedChange = { checked ->
                                update(settings.copy(graphicElements = editableGraphics.map { if (it.id == element.id) it.copy(visible = checked) else it }))
                            })
                            Text("Wyświetl")
                            TextButton(onClick = { update(settings.copy(graphicElements = editableGraphics.filterNot { it.id == element.id })) }) { Text("Usuń") }
                        }
                        if (expandedGraphicId == element.id) {
                        GraphicAssetPreviewGrid(
                            title = "Grafika — dowolny zasób", selectedId = element.assetId,
                            choices = remember(documentKey, assets) {
                                listOf(Triple("", "Bez grafiki", null)) + assets.filter { it.kind in setOf(
                                    "Herb", "Godło", "Logo", "Flaga", "Symbol", "Pieczęć", "Wzór podpisu odręcznego",
                                    "Pozostałe", "Fotografia", "Znak wodny", "Ikona", "Ikona wektorowa", "Ikona wektorowa kafelka",
                                    "Tło wektorowe", "Tło graficzne", "Grafika wektorowa tła kafelków",
                                    "Animowany hologram", "Tło dokumentu", "Tło kafelka")
                                }.distinctBy { it.id }.map { Triple(it.id, it.label, previewThumbnail(context, it.id)) }
                            },
                            onSelect = { selected -> update(settings.copy(graphicElements = editableGraphics.map { if (it.id == element.id) it.copy(assetId = selected) else it })) }
                        )
                        OutlinedButton(onClick = { selectedGraphicSlot = element.id; genericGraphicPicker.launch(arrayOf("image/png", "image/jpeg", "image/webp", "image/svg+xml")) },
                            modifier = Modifier.fillMaxWidth()) { Text("Wczytaj dowolną grafikę lub SVG") }
                        OutlinedTextField(value = element.caption,
                            onValueChange = { caption -> update(settings.copy(graphicElements = editableGraphics.map { if (it.id == element.id) it.copy(caption = caption) else it })) },
                            label = { Text("Podpis — opcjonalny") }, modifier = Modifier.fillMaxWidth(), minLines = 1, maxLines = 3)
                        Text("Rozmiar grafiki: ${"%.2f".format(element.scale)}")
                        Slider(element.scale, { scale -> update(settings.copy(graphicElements = editableGraphics.map { if (it.id == element.id) it.copy(scale = scale) else it })) }, valueRange = 0.25f..6f)
                        CredentialImageFilterPicker(effectiveGraphicImageFilter(settings, element)) { mode ->
                            update(settings.copy(graphicElements = editableGraphics.map {
                                if (it.id == element.id) it.copy(imageFilter = mode) else it
                            }))
                        }
                        Text("Jednolity kolor grafiki ma pierwszeństwo przed filtrem.", style = MaterialTheme.typography.bodySmall)
                        Text("Kolor grafiki i podpisu")
                        OutlinedTextField(
                            value = element.tintColor,
                            onValueChange = { color ->
                                update(settings.copy(graphicElements = editableGraphics.map {
                                    if (it.id == element.id) it.copy(tintColor = color.take(9).uppercase()) else it
                                }))
                            },
                            label = { Text("Kolor HEX — puste pole zachowuje oryginał") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("" to "Oryginalny", "#FF000000" to "Czarny", "#FF17365D" to "Granat",
                                "#FFB5122B" to "Czerwony", "#FF167A50" to "Zielony", "#FFB8860B" to "Złoty").forEach { (color, label) ->
                                FilterChip(selected = element.tintColor == color,
                                    onClick = { update(settings.copy(graphicElements = editableGraphics.map { if (it.id == element.id) it.copy(tintColor = color) else it })) },
                                    label = { Text(label) })
                            }
                        }
                        Text("Przesunięcie poziome: ${element.x.toInt()} dp")
                        Slider(element.x, { x -> update(settings.copy(graphicElements = editableGraphics.map { if (it.id == element.id) it.copy(x = x) else it })) }, valueRange = -180f..360f)
                        Text("Przesunięcie pionowe: ${element.y.toInt()} dp")
                        Slider(element.y, { y -> update(settings.copy(graphicElements = editableGraphics.map { if (it.id == element.id) it.copy(y = y) else it })) }, valueRange = -180f..240f)
                        Text("Obrót: ${element.rotation.toInt()}°")
                        Slider(element.rotation, { rotation -> update(settings.copy(graphicElements = editableGraphics.map { if (it.id == element.id) it.copy(rotation = rotation) else it })) }, valueRange = -180f..180f)
                        if (element.caption.isNotBlank()) {
                            Text("Rozmiar podpisu: ${"%.2f".format(element.captionScale)}")
                            Slider(element.captionScale, { scale -> update(settings.copy(graphicElements = editableGraphics.map { if (it.id == element.id) it.copy(captionScale = scale) else it })) }, valueRange = 0.5f..4f)
                            SimpleGraphicCaptionPosition(element.captionPosition) { position ->
                                update(settings.copy(graphicElements = editableGraphics.map { if (it.id == element.id) it.copy(captionPosition = position) else it }))
                            }
                            Text("Justowanie podpisu")
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Lewo", "Środek", "Prawo").forEach { alignment ->
                                    FilterChip(selected = element.captionAlignment == alignment,
                                        onClick = { update(settings.copy(graphicElements = editableGraphics.map { if (it.id == element.id) it.copy(captionAlignment = alignment) else it })) },
                                        label = { Text(alignment) })
                                }
                            }
                        }
                        }
                    }
                }
            }
            OutlinedButton(onClick = {
                val id = "graphic-${java.util.UUID.randomUUID()}"
                update(settings.copy(graphicElements = editableGraphics + CredentialGraphicElement(id = id)))
            }, modifier = Modifier.fillMaxWidth()) { Text("Dodaj element graficzny (${editableGraphics.size + 1})") }
            Text("Widoczność pól ustawiasz bezpośrednio przy odpowiednim polu danych.", style = MaterialTheme.typography.bodySmall)
            }
            }
            CollapsibleGraphicSettingsSection("Herb, godło, flaga i logo") {
            Text(
                if (documentKey == GLOBAL_LEGITIMACY_APPEARANCE_KEY) "Wybierz wspólne zasoby graficzne dla wszystkich legitymacji."
                else "Wybierz zasoby graficzne przypisane do tego dokumentu.",
                style = MaterialTheme.typography.bodySmall
            )
            GraphicAssetPreviewGrid(
                title = "Herb / godło — wybierz podgląd",
                selectedId = settings.crestAssetId,
                choices = remember(documentKey, assets) {
                    listOf(Triple("", "Brak herbu", null)) + assets.filter { it.kind == "Herb" || it.kind == "Godło" }
                        .map { Triple(it.id, it.label, previewThumbnail(context, it.id)) }
                },
                onSelect = { update(settings.copy(crestAssetId = it)) }
            )
            OutlinedButton(onClick = { crestPicker.launch(arrayOf("image/png", "image/jpeg", "image/webp", "image/svg+xml")) }, modifier = Modifier.fillMaxWidth()) {
                Text("Wczytaj własny herb")
            }
            Text("Dwuwierszowy napis obok godła / herbu", fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = settings.crestCaption,
                onValueChange = { update(settings.copy(crestCaption = it)) },
                label = { Text("Napis, np. Rzeczpospolita\nPolska") },
                placeholder = { Text("Rzeczpospolita\nPolska") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 2
            )
            Box {
                OutlinedButton(onClick = { positionMenu = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Położenie napisu: ${settings.captionPosition}")
                }
                DropdownMenu(expanded = positionMenu, onDismissRequest = { positionMenu = false }) {
                    listOf("Nad herbem", "Pod herbem", "Po lewej", "Po prawej").forEach { position ->
                        DropdownMenuItem(text = { Text(position) }, onClick = {
                            update(settings.copy(captionPosition = position)); positionMenu = false
                        })
                    }
                }
            }
            GraphicAssetPreviewGrid(
                title = "Flaga — wybierz podgląd",
                selectedId = settings.flagAssetId,
                choices = remember(documentKey, assets) {
                    listOf(Triple("", "Brak własnej flagi", null)) + assets.filter { it.kind == "Flaga" }
                        .map { Triple(it.id, it.label, previewThumbnail(context, it.id)) }
                },
                onSelect = { update(settings.copy(flagAssetId = it)) }
            )
            OutlinedButton(onClick = { flagPicker.launch(arrayOf("image/png", "image/jpeg", "image/webp", "image/svg+xml")) }, modifier = Modifier.fillMaxWidth()) {
                Text("Wczytaj własną flagę")
            }
            GraphicAssetPreviewGrid(
                title = "Logo wystawcy — wybierz podgląd",
                selectedId = settings.logoAssetId,
                choices = remember(documentKey, assets) {
                    listOf(Triple("", "Brak własnego logo", null)) + assets.filter { it.kind == "Logo" }
                        .map { Triple(it.id, it.label, previewThumbnail(context, it.id)) }
                },
                onSelect = { update(settings.copy(logoAssetId = it)) }
            )
            OutlinedButton(onClick = { logoPicker.launch(arrayOf("image/png", "image/jpeg", "image/webp", "image/svg+xml")) }, modifier = Modifier.fillMaxWidth()) {
                Text("Wczytaj własne logo")
            }
            if (!assetSelectionOnly) CredentialImageFilterPicker(settings.logoImageFilter) {
                update(settings.copy(logoImageFilter = it))
            }
            }
            CollapsibleGraphicSettingsSection("Tła legitymacji i kafelków") {
            if (!assetSelectionOnly) CredentialImageFilterPicker(settings.backgroundImageFilter) {
                update(settings.copy(backgroundImageFilter = it))
            }
            val backgroundChoices = remember(documentKey, assets) { listOf(Triple("", "Domyślne tło", null)) +
                builtInCredentialBackgrounds.map { (resourceName, label) ->
                    val id = BUILTIN_BACKGROUND_PREFIX + resourceName
                    Triple(id, label, previewThumbnail(context, id))
                } + assets.filter { it.kind == "Tło dokumentu" }
                    .map { Triple(it.id, it.label, previewThumbnail(context, it.id)) }
            }
            Text("Tło legitymacji", fontWeight = FontWeight.SemiBold)
            Text("Wybierz tło z katalogu", style = MaterialTheme.typography.bodySmall)
            GraphicAssetPreviewGrid(
                title = "Tło legitymacji — wybierz podgląd",
                selectedId = settings.backgroundAssetId,
                choices = backgroundChoices,
                onSelect = { update(settings.copy(backgroundAssetId = it)) }
            )
            OutlinedButton(onClick = { backgroundPicker.launch(arrayOf("image/png", "image/jpeg", "image/webp", "image/svg+xml")) }, modifier = Modifier.fillMaxWidth()) {
                Text("Wczytaj własne tło")
            }
            GraphicAssetPreviewGrid(
                title = "Tło kafelka dokumentu — wybierz podgląd",
                selectedId = settings.tileBackgroundAssetId,
                choices = remember(documentKey, assets) { listOf(Triple("", "Domyślne tło kafelka", null)) +
                    builtInCredentialBackgrounds.map { (resourceName, label) ->
                        val id = BUILTIN_BACKGROUND_PREFIX + resourceName
                        Triple(id, label, previewThumbnail(context, id))
                    } + assets.filter { it.kind == "Tło kafelka" || it.kind == "Tło dokumentu" }
                        .map { Triple(it.id, it.label, previewThumbnail(context, it.id)) } },
                onSelect = { update(settings.copy(tileBackgroundAssetId = it)) }
            )
            OutlinedButton(onClick = { tileBackgroundPicker.launch(arrayOf("image/png", "image/jpeg", "image/webp", "image/svg+xml")) },
                modifier = Modifier.fillMaxWidth()) { Text("Wczytaj własne tło kafelka") }

            val isGlobalDocumentAppearance = documentKey == GLOBAL_LEGITIMACY_APPEARANCE_KEY
            val selectedDocumentTileVectorBackground = if (isGlobalDocumentAppearance) {
                settings.tileVectorBackgroundAssetId
            } else {
                context.getSharedPreferences("legitimacy_preview_preferences", Context.MODE_PRIVATE)
                    .getString("${documentKey}_tile_vector_background", "").orEmpty()
            }
            Text("Wektorowe tło kafelka dokumentu — wybierz podgląd", fontWeight = FontWeight.SemiBold)
            GraphicAssetPreviewGrid(
                title = if (isGlobalDocumentAppearance)
                    "Wspólne wektorowe tło kafelków wszystkich dokumentów"
                else "Wektorowe tło kafelka tego dokumentu",
                selectedId = selectedDocumentTileVectorBackground,
                choices = remember(documentKey, assets) {
                    listOf(Triple("", if (isGlobalDocumentAppearance) "Domyślne wspólne tło" else "Użyj wspólnego tła dokumentów", null)) +
                        assets.filter { it.kind == "Grafika wektorowa tła kafelków" }
                            .map { Triple(it.id, it.label, previewThumbnail(context, it.id)) }
                },
                onSelect = { update(settings.copy(tileVectorBackgroundAssetId = it)) }
            )
            Text(
                if (isGlobalDocumentAppearance)
                    "Wspólne tło jest używane przez wszystkie dokumenty w Główne → Dokumenty, zarówno pogrupowane, jak i niepogrupowane. Dokument może otrzymać własne tło w jego ustawieniach."
                else
                    "Wybór grafiki zastępuje wspólne tło wyłącznie dla tego dokumentu. Opcja „Użyj wspólnego tła dokumentów” przywraca dziedziczenie ustawienia globalnego.",
                style = MaterialTheme.typography.bodySmall
            )
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tileVectorMotifOptions.forEach { (id, label) ->
                    FilterChip(selected = settings.tileVectorMotifId == id, onClick = { update(settings.copy(tileVectorMotifId = id)) }, label = { Text(label) })
                }
            }
            }
            CollapsibleGraphicSettingsSection("Miniikony kafelków") {
            Text("Miniikona kafelka", fontWeight = FontWeight.SemiBold)
            val iconChoices = remember(context) {
                listOf("" to "Automatyczna") + tileIconChoices.filter {
                    context.resources.getIdentifier(it.first, "drawable", context.packageName) != 0
                }
            }
            iconChoices.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    row.forEach { (id, label) ->
                        val resourceId = if (id.isBlank()) 0 else context.resources.getIdentifier(id, "drawable", context.packageName)
                        Card(Modifier.weight(1f).clickable { update(settings.copy(tileIconAssetId = id)) },
                            border = androidx.compose.foundation.BorderStroke(if (settings.tileIconAssetId == id) 2.dp else 1.dp,
                                if (settings.tileIconAssetId == id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)) {
                            Column(Modifier.fillMaxWidth().padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (resourceId != 0) Image(painterResource(resourceId), contentDescription = label,
                                    modifier = Modifier.size(30.dp), contentScale = ContentScale.Fit)
                                else Icon(Icons.Filled.MoreVert, contentDescription = label, modifier = Modifier.size(30.dp))
                                Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 2)
                            }
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            }
            CollapsibleGraphicSettingsSection("Hologram i animacja") {
            Text("Animowany hologram", fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = settings.showHologram, onCheckedChange = { update(settings.copy(showHologram = it)) })
                Text("Wyświetlaj animowany hologram na legitymacji")
            }
            GraphicAssetPreviewGrid(
                title = "Wybór hologramu z zasobów — podgląd",
                selectedId = settings.hologramAssetId,
                choices = remember(documentKey, assets) {
                    assets.filter { it.kind == "Animowany hologram" }
                        .map { Triple(it.id, it.label, previewThumbnail(context, it.id)) }
                },
                onSelect = { update(settings.copy(hologramAssetId = it)) }
            )
            if (!assetSelectionOnly) CredentialImageFilterPicker(settings.hologramImageFilter) {
                update(settings.copy(hologramImageFilter = it))
            }
            Text("Przezroczystość hologramu: ${(settings.hologramAlpha * 100).toInt()}%")
            Slider(settings.hologramAlpha, { update(settings.copy(hologramAlpha = it)) }, valueRange = 0f..1f)
            Text("Rozmiar hologramu: ${"%.2f".format(settings.hologramScale)}")
            Slider(settings.hologramScale, { update(settings.copy(hologramScale = it)) }, valueRange = 0.45f..1.8f)
            Text("Położenie poziome hologramu: ${settings.hologramOffsetX.toInt()} dp")
            Slider(settings.hologramOffsetX, { update(settings.copy(hologramOffsetX = it)) }, valueRange = -120f..120f)
            Text("Położenie pionowe hologramu: ${settings.hologramOffsetY.toInt()} dp")
            Slider(settings.hologramOffsetY, { update(settings.copy(hologramOffsetY = it)) }, valueRange = -120f..120f)
            }
            CollapsibleGraphicSettingsSection("Paleta kolorów kafelków") {
            Text("Kolor gradientowego tła kafelka — paleta heraldyczna", fontWeight = FontWeight.SemiBold)
            tileGradientPaletteOptions.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { palette ->
                        FilterChip(selected = settings.tileGradientPaletteId == palette.id,
                            onClick = { update(settings.copy(tileGradientPaletteId = palette.id)) },
                            label = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    palette.colors.forEach { hex ->
                                        Box(Modifier.size(10.dp).clip(RoundedCornerShape(50))
                                            .background(Color(android.graphics.Color.parseColor(hex))))
                                    }
                                    Text(palette.label, style = MaterialTheme.typography.labelSmall)
                                }
                            })
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            }
            if (message.isNotBlank()) Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            if (!assetSelectionOnly) {
            CollapsibleGraphicSettingsSection("Typografia etykiet i danych") {
            Text("Typografia etykiet", fontWeight = FontWeight.SemiBold)
            Text("Skala etykiet: ${"%.2f".format(settings.labelScale)}")
            Slider(settings.labelScale, { update(settings.copy(labelScale = it)) }, valueRange = 0.6f..2f)
            Text("Obrót etykiet: ${settings.labelRotation.toInt()}°")
            Slider(settings.labelRotation, { update(settings.copy(labelRotation = it)) }, valueRange = -180f..180f)
            Text("Przesunięcie etykiet X: ${settings.labelOffsetX.toInt()} dp")
            Slider(settings.labelOffsetX, { update(settings.copy(labelOffsetX = it)) }, valueRange = -40f..40f)
            Text("Przesunięcie etykiet Y: ${settings.labelOffsetY.toInt()} dp")
            Slider(settings.labelOffsetY, { update(settings.copy(labelOffsetY = it)) }, valueRange = -40f..40f)
            Text("Typografia danych", fontWeight = FontWeight.SemiBold)
            Text("Skala danych: ${"%.2f".format(settings.valueScale)}")
            Slider(settings.valueScale, { update(settings.copy(valueScale = it)) }, valueRange = 0.6f..2f)
            Text("Obrót danych: ${settings.valueRotation.toInt()}°")
            Slider(settings.valueRotation, { update(settings.copy(valueRotation = it)) }, valueRange = -180f..180f)
            Text("Przesunięcie danych X: ${settings.valueOffsetX.toInt()} dp")
            Slider(settings.valueOffsetX, { update(settings.copy(valueOffsetX = it)) }, valueRange = -40f..40f)
            Text("Przesunięcie danych Y: ${settings.valueOffsetY.toInt()} dp")
            Slider(settings.valueOffsetY, { update(settings.copy(valueOffsetY = it)) }, valueRange = -40f..40f)
            var fontMenu by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { fontMenu = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Krój pisma: " + when (settings.fontFamily) {
                        "serif" -> "Szeryfowy"
                        "mono" -> "Monospace"
                        "cursive" -> "Ozdobny"
                        else -> "Bezszeryfowy"
                    })
                }
                DropdownMenu(expanded = fontMenu, onDismissRequest = { fontMenu = false }) {
                    listOf("sans" to "Bezszeryfowy (systemowy)", "serif" to "Szeryfowy (systemowy)",
                        "mono" to "Monospace (systemowy)", "cursive" to "Ozdobny (systemowy)").forEach { (id, label) ->
                        DropdownMenuItem(text = { Text(label) }, onClick = {
                            update(settings.copy(fontFamily = id)); fontMenu = false
                        })
                    }
                }
            }
            }
            CollapsibleGraphicSettingsSection("Przywracanie ustawień") {
            OutlinedButton(onClick = {
                update(settings.copy(graphicElements = defaultCredentialGraphicElements(settings).mapIndexed { index, element -> element.copy(x = if (index == 1) 76f else 0f, y = 0f, scale = 1f, rotation = 0f, captionScale = 1f) }, graphicScale = 1f, graphicRotation = 0f, graphicOffsetX = 0f,
                    graphicOffsetY = 0f, crestScale = 1f, crestRotation = 0f, crestOffsetX = 0f,
                    crestOffsetY = 0f, flagScale = 1f, flagRotation = 0f, flagOffsetX = 0f,
                    flagOffsetY = 0f, labelScale = 1f, labelRotation = 0f, labelOffsetX = 0f,
                    labelOffsetY = 0f, valueScale = 1f, valueRotation = 0f, valueOffsetX = 0f,
                    valueOffsetY = 0f, fontFamily = "sans"))
            }, modifier = Modifier.fillMaxWidth()) { Text("Przywróć domyślne przekształcenia") }
            }
            if (showCredentialPreview) {
                CollapsibleGraphicSettingsSection("Podgląd legitymacji") {
                CredentialTemplatePreview(documentKey, settings, assetRevision)
                Text("Wspólny schemat edycji zachowuje indywidualne zasoby i dane wybranego dokumentu.", style = MaterialTheme.typography.labelSmall)
                }
            }
            } else {
                Text("Przypisanie grafiki dotyczy wyłącznie tego dokumentu i nie zmienia pozostałych legitymacji.", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun SimpleGraphicCaptionPosition(value: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text("Położenie podpisu: $value") }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf("Po prawej", "Po lewej", "Nad grafiką", "Pod grafiką").forEach { position ->
                DropdownMenuItem(text = { Text(position) }, onClick = { onSelect(position); expanded = false })
            }
        }
    }
}

@Composable
internal fun LegitimacyHeraldry(
    settings: LegitimacyPreviewSettings,
    documentKey: String,
    vertical: Boolean = false,
    assetRevision: Int = 0,
    title: String = "DOKUMENT",
    subtitle: String = ""
) {
    val context = LocalContext.current
    val assignedCrest = remember(documentKey, assetRevision, title) {
        DocumentBrandStore.imageForDocument(context, documentKey, title, "Herb")
            ?: DocumentBrandStore.imageForDocument(context, documentKey, title, "Godło")
            ?: defaultDocumentEmblem(context, title)
    }
    val assignedFlag = remember(documentKey, assetRevision, title) {
        DocumentBrandStore.imageForDocument(context, documentKey, title, "Flaga") ?: defaultDocumentFlag(context, title)
    }
    val elements = remember(settings.graphicElements, settings.crestAssetId, settings.flagAssetId, settings.crestCaption,
        settings.showFlag, settings.showCrest, settings.flagScale, settings.crestScale, settings.flagOffsetX, settings.flagOffsetY,
        settings.crestOffsetX, settings.crestOffsetY, settings.flagRotation, settings.crestRotation) {
        defaultCredentialGraphicElements(settings)
    }
    val geometryFactor = if (vertical) 1f else 0.55f
    val heraldryHeight = elements.filter { it.visible }.maxOfOrNull { element ->
        (element.y + 46f * element.scale + if (element.caption.isBlank()) 0f else 22f * element.captionScale) * geometryFactor
    }?.coerceIn(132f, 380f) ?: 132f
    Box(Modifier.fillMaxWidth().height(if (vertical) heraldryHeight.dp else heraldryHeight.coerceAtMost(220f).dp)) {
        elements.forEachIndexed { index, element ->
            if (element.visible) {
                val fallback = when (element.id) { "graphic-1" -> assignedFlag; "graphic-2" -> assignedCrest; else -> null }
                val bitmap = remember(element.assetId, fallback, assetRevision) {
                    element.assetId.takeIf { it.isNotBlank() }?.let { DocumentBrandStore.preview(context, it) } ?: fallback
                }
                Row(
                    modifier = Modifier.offset(x = (element.x * geometryFactor).dp, y = (element.y * geometryFactor).dp).graphicsLayer { rotationZ = element.rotation },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (element.captionPosition == "Po lewej" && element.caption.isNotBlank()) {
                        Text(element.caption, fontSize = (10f * element.captionScale * geometryFactor).sp,
                            lineHeight = (12f * element.captionScale * geometryFactor).sp, fontWeight = FontWeight.SemiBold,
                            textAlign = credentialCaptionTextAlign(element.captionAlignment),
                            color = credentialFontColor(element.tintColor.ifBlank { settings.fontColor }))
                    }
                    if (element.captionPosition == "Nad grafiką" || element.captionPosition == "Pod grafiką") {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (element.captionPosition == "Nad grafiką" && element.caption.isNotBlank()) {
                                Text(element.caption, modifier = Modifier.fillMaxWidth(), fontSize = (10f * element.captionScale * geometryFactor).sp,
                                    lineHeight = (12f * element.captionScale * geometryFactor).sp, fontWeight = FontWeight.SemiBold,
                                    textAlign = credentialCaptionTextAlign(element.captionAlignment),
                                    color = credentialFontColor(element.tintColor.ifBlank { settings.fontColor }))
                            }
                            if (bitmap != null) Image(bitmap.asImageBitmap(),
                                contentDescription = "Element graficzny legitymacji ${index + 1}",
                                modifier = Modifier.size((46f * element.scale * geometryFactor).dp), contentScale = ContentScale.Fit,
                                colorFilter = element.tintColor.takeIf { it.isNotBlank() }?.let { ColorFilter.tint(credentialFontColor(it)) }
                                    ?: credentialImageColorFilter(effectiveGraphicImageFilter(settings, element)))
                            if (element.captionPosition == "Pod grafiką" && element.caption.isNotBlank()) {
                                Text(element.caption, modifier = Modifier.fillMaxWidth(), fontSize = (10f * element.captionScale * geometryFactor).sp,
                                    lineHeight = (12f * element.captionScale * geometryFactor).sp, fontWeight = FontWeight.SemiBold,
                                    textAlign = credentialCaptionTextAlign(element.captionAlignment),
                                    color = credentialFontColor(element.tintColor.ifBlank { settings.fontColor }))
                            }
                        }
                    } else {
                        if (bitmap != null) Image(bitmap.asImageBitmap(),
                            contentDescription = "Element graficzny legitymacji ${index + 1}",
                            modifier = Modifier.size((46f * element.scale * geometryFactor).dp), contentScale = ContentScale.Fit,
                            colorFilter = element.tintColor.takeIf { it.isNotBlank() }?.let { ColorFilter.tint(credentialFontColor(it)) }
                                ?: credentialImageColorFilter(effectiveGraphicImageFilter(settings, element)))
                        if (element.captionPosition != "Po lewej" && element.caption.isNotBlank()) {
                            Text(element.caption, fontSize = (10f * element.captionScale * geometryFactor).sp,
                                lineHeight = (12f * element.captionScale * geometryFactor).sp, fontWeight = FontWeight.SemiBold,
                                textAlign = credentialCaptionTextAlign(element.captionAlignment),
                                color = credentialFontColor(element.tintColor.ifBlank { settings.fontColor }))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CredentialFieldValue(
    item: Triple<String, String, String>,
    labelFontSize: androidx.compose.ui.unit.TextUnit,
    valueFontSize: androidx.compose.ui.unit.TextUnit,
    settings: LegitimacyPreviewSettings
) {
    val family = sharedDocumentPreviewFontFamily(settings.fontFamily)
    val reservedGap = (
        4f +
            kotlin.math.abs(settings.valueOffsetY - settings.labelOffsetY) +
            (valueFontSize.value * (settings.valueScale - 1f).coerceAtLeast(0f)) +
            (labelFontSize.value * (settings.labelScale - 1f).coerceAtLeast(0f))
        ).coerceIn(4f, 96f).dp
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(reservedGap)) {
        Text(item.third.ifBlank { "—" }, modifier = Modifier.fillMaxWidth().graphicsLayer {
                rotationZ = settings.valueRotation
                translationX = settings.valueOffsetX * density
                translationY = settings.valueOffsetY * density
            },
            fontSize = valueFontSize * settings.valueScale,
            lineHeight = valueFontSize * settings.valueScale * 1.2f,
            fontFamily = family,
            color = if (settings.fontColor.isBlank()) MaterialTheme.colorScheme.onSurface else credentialFontColor(settings.fontColor),
            fontWeight = FontWeight.SemiBold, maxLines = 2, softWrap = true,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        Text(item.second, modifier = Modifier.fillMaxWidth().graphicsLayer {
                rotationZ = settings.labelRotation
                translationX = settings.labelOffsetX * density
                translationY = settings.labelOffsetY * density
            },
            fontSize = labelFontSize * settings.labelScale,
            lineHeight = labelFontSize * settings.labelScale * 1.2f,
            fontFamily = family,
            color = if (settings.fontColor.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else credentialFontColor(settings.fontColor),
            fontWeight = FontWeight.Medium, maxLines = 2, softWrap = true,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

private fun credentialCaptionTextAlign(value: String): androidx.compose.ui.text.style.TextAlign = when (value) {
    "Lewo" -> androidx.compose.ui.text.style.TextAlign.Start
    "Prawo" -> androidx.compose.ui.text.style.TextAlign.End
    else -> androidx.compose.ui.text.style.TextAlign.Center
}

private fun credentialFontColor(value: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(value.ifBlank { "#FF000000" }))
}.getOrDefault(Color.Black)

internal fun effectivePhotoImageFilter(settings: LegitimacyPreviewSettings): String =
    settings.photoImageFilter.ifBlank { settings.imageFilter }

internal fun effectiveGraphicImageFilter(settings: LegitimacyPreviewSettings, element: CredentialGraphicElement): String =
    element.imageFilter.ifBlank { if (element.id == "graphic-2") settings.imageFilter else "none" }

@Composable
private fun CredentialImageFilterPicker(selected: String, onSelect: (String) -> Unit) {
    Text("Filtr grafiki", fontWeight = FontWeight.SemiBold)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("none" to "Oryginał", "grayscale" to "Czerń i biel", "sepia" to "Sepia").forEach { (id, label) ->
            FilterChip(selected = selected == id, onClick = { onSelect(id) }, label = { Text(label) })
        }
    }
}

private fun credentialImageColorFilter(mode: String): ColorFilter? {
    val matrix = when (mode) {
        "grayscale" -> ColorMatrix().apply { setToSaturation(0f) }
        "sepia" -> ColorMatrix(floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 0f,
            0.349f, 0.686f, 0.168f, 0f, 0f,
            0.272f, 0.534f, 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        ))
        else -> return null
    }
    return ColorFilter.colorMatrix(matrix)
}

internal fun PreviewAxis.androidSensorAxis(): Int = when (this) {
    PreviewAxis.X -> android.hardware.SensorManager.AXIS_X
    PreviewAxis.Y -> android.hardware.SensorManager.AXIS_Y
    PreviewAxis.MINUS_X -> android.hardware.SensorManager.AXIS_MINUS_X
    PreviewAxis.MINUS_Y -> android.hardware.SensorManager.AXIS_MINUS_Y
}

@Composable
internal fun UnifiedCredentialCard(
    documentKey: String,
    title: String,
    subtitle: String,
    holderName: String,
    fields: List<Triple<String, String, String>>,
    settings: LegitimacyPreviewSettings,
    photo: Bitmap? = null,
    fallbackBackgroundRes: Int = R.drawable.tlo_legitymacji_szare,
    assetRevision: Int = 0,
    validity: Boolean? = null
) {
    val context = LocalContext.current
    var showQr by remember(documentKey) { mutableStateOf(false) }
    var showInfo by remember(documentKey) { mutableStateOf(false) }
    var showIdentityDetails by remember(documentKey) { mutableStateOf(false) }
    var showShortcuts by remember(documentKey) { mutableStateOf(false) }
    var animationRequested by remember(documentKey) { mutableStateOf(DEFAULT_PREVIEW_MOTION_REQUESTED) }
    val motionEnvironment = rememberPreviewMotionEnvironment()
    val motionAllowed = motionEnvironment.allowed
    val animationEnabled = motionEnvironment.isActive(animationRequested)
    LaunchedEffect(motionEnvironment) {
        // Do not clear the default request before the system observer has resumed.
        // Confirmed system reduced-motion still stops motion until explicitly requested again.
        if (motionEnvironment.shouldClearRequest()) animationRequested = false
    }
    val sensorTilt = remember(documentKey) { PreviewTiltState() }
    var motionSensorActive by remember(documentKey) { mutableStateOf(false) }
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as? android.hardware.SensorManager
    }
    val motionSensors = remember(sensorManager) {
        // Najpierw pełny wektor orientacji, następnie wariant bez magnetometru.
        listOfNotNull(
            sensorManager?.getDefaultSensor(android.hardware.Sensor.TYPE_ROTATION_VECTOR),
            sensorManager?.getDefaultSensor(android.hardware.Sensor.TYPE_GAME_ROTATION_VECTOR)
        )
    }
    val motionView = androidx.compose.ui.platform.LocalView.current
    if (animationEnabled && motionSensors.isNotEmpty() && sensorManager != null) {
        LifecycleResumeEffect(Triple(documentKey, motionSensors, sensorManager), motionView) {
            val rotationMatrix = FloatArray(9)
            val screenMatrix = FloatArray(9)
            val orientation = FloatArray(3)
            val session = PreviewMotionSession()
            var registeredSensor: android.hardware.Sensor? = null
            val listener = object : android.hardware.SensorEventListener {
                override fun onSensorChanged(event: android.hardware.SensorEvent) {
                    if (event.sensor != registeredSensor) return
                    if (!isUsablePreviewRotationVector(event.values)) return
                    android.hardware.SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    val displayRotation = when (motionView.display?.rotation) {
                        android.view.Surface.ROTATION_0 -> PreviewDisplayRotation.NATURAL
                        android.view.Surface.ROTATION_90 -> PreviewDisplayRotation.QUARTER
                        android.view.Surface.ROTATION_180 -> PreviewDisplayRotation.HALF
                        android.view.Surface.ROTATION_270 -> PreviewDisplayRotation.THREE_QUARTERS
                        else -> return
                    }
                    if (!android.hardware.SensorManager.remapCoordinateSystem(
                            rotationMatrix, displayRotation.x.androidSensorAxis(),
                            displayRotation.y.androidSensorAxis(), screenMatrix
                        )) return
                    android.hardware.SensorManager.getOrientation(screenMatrix, orientation)
                    // Osie podglądu odpowiadają aktualnemu obrotowi ekranu.
                    val tilt = session.sample(
                        Math.toDegrees(orientation[1].toDouble()).toFloat(),
                        Math.toDegrees(orientation[2].toDouble()).toFloat(),
                        event.timestamp,
                        displayRotation
                    ) ?: return
                    sensorTilt.update(tilt)
                }
                override fun onAccuracyChanged(sensor: android.hardware.Sensor?, accuracy: Int) = Unit
            }
            motionSensorActive = session.start {
                registeredSensor = registerPreviewSensor(motionSensors) { candidate ->
                    sensorManager.registerListener(
                        listener,
                        candidate,
                        android.hardware.SensorManager.SENSOR_DELAY_GAME
                    )
                }
                registeredSensor != null
            }
            onPauseOrDispose {
                try {
                    session.stop { sensorManager.unregisterListener(listener) }
                } finally {
                    registeredSensor = null
                    motionSensorActive = false
                    sensorTilt.reset()
                }
            }
        }
    }
    val animationRotation by animateFloatAsState(
        targetValue = if (animationEnabled) 7f else 0f,
        animationSpec = if (motionAllowed && motionEnvironment.resumed) tween(durationMillis = 650) else snap(),
        label = "credential-card-animation"
    )
    // Devices without an available rotation sensor still display real, gentle 3D motion.
    // The transition leaves composition immediately on pause, opt-out or successful sensor registration.
    val fallbackRotation = if (animationEnabled && !motionSensorActive) {
        val transition = rememberInfiniteTransition(label = "credential-sensorless-motion")
        transition.animateFloat(
            initialValue = -3f, targetValue = 3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ), label = "credential-sensorless-rotation"
        )
    } else null
    val photoFilter = credentialImageColorFilter(effectivePhotoImageFilter(settings))
    val horizontal = settings.orientation == "POZIOMA"
    val cardShape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)
    val background = remember(settings.backgroundAssetId, documentKey, assetRevision, title, fallbackBackgroundRes) {
        settings.backgroundAssetId.takeIf { it.isNotBlank() }?.let { selected ->
            credentialBackgroundResourceId(context, selected)?.let { BitmapFactory.decodeResource(context.resources, it) }
                ?: DocumentBrandStore.preview(context, selected)
        }
            ?: DocumentBrandStore.imageForDocument(context, documentKey, title, "Tło dokumentu")
            ?: if (fallbackBackgroundRes != R.drawable.tlo_legitymacji_szare) {
                BitmapFactory.decodeResource(context.resources, fallbackBackgroundRes)
            } else {
                defaultDocumentBackground(context, title)
                    ?: BitmapFactory.decodeResource(context.resources, fallbackBackgroundRes)
            }
    }
    val bumpMapBitmap = remember(settings.bumpMapAssetId, background, assetRevision) {
        credentialBumpMapBitmap(context, settings.bumpMapAssetId, background)
    }
    // Jeżeli użytkownik nie wskazał osobnego pliku mapy, relief jest tworzony
    // bezpośrednio z aktualnej grafiki danej warstwy — bez dodatkowych plików źródłowych.
    val photoOpticalBitmap = remember(settings.photoBumpMapAssetId, photo, assetRevision) {
        credentialBumpMapBitmap(context, settings.photoBumpMapAssetId, photo)
    }
    val crestSourceBitmap = remember(settings.crestAssetId, documentKey, title, assetRevision) {
        settings.crestAssetId.takeIf { it.isNotBlank() }?.let { DocumentBrandStore.preview(context, it) }
            ?: DocumentBrandStore.imageForDocument(context, documentKey, title, "Herb")
            ?: defaultDocumentEmblem(context, title)
    }
    val crestOpticalBitmap = remember(settings.crestBumpMapAssetId, crestSourceBitmap, assetRevision) {
        credentialBumpMapBitmap(context, settings.crestBumpMapAssetId, crestSourceBitmap)
    }
    val logoSourceBitmap = remember(settings.logoAssetId, documentKey, title, assetRevision) {
        settings.logoAssetId.takeIf { it.isNotBlank() }?.let { DocumentBrandStore.preview(context, it) }
            ?: DocumentBrandStore.imageForDocument(context, documentKey, title, "Logo")
    }
    val logoOpticalBitmap = remember(settings.logoBumpMapAssetId, logoSourceBitmap, assetRevision) {
        credentialBumpMapBitmap(context, settings.logoBumpMapAssetId, logoSourceBitmap)
    }
    val watermarkSourceBitmap = remember(documentKey, title) {
        credentialTextReliefBitmap("WZÓR • ${title.uppercase()}")
    }
    val watermarkOpticalBitmap = remember(settings.watermarkBumpMapAssetId, watermarkSourceBitmap, assetRevision) {
        credentialBumpMapBitmap(context, settings.watermarkBumpMapAssetId, watermarkSourceBitmap)
    }
    val hologramSourceBitmap = remember(settings.hologramAssetId, assetRevision) {
        settings.hologramAssetId.takeIf { it.isNotBlank() }?.let { DocumentBrandStore.preview(context, it) }
    }
    val hologramOpticalBitmap = remember(settings.hologramBumpMapAssetId, hologramSourceBitmap, assetRevision) {
        credentialBumpMapBitmap(context, settings.hologramBumpMapAssetId, hologramSourceBitmap)
    }
    val opticalView = androidx.compose.ui.platform.LocalView.current
    val opticalGrid = remember(context, settings.opticalQuality, opticalView.isHardwareAccelerated) {
        credentialOpticalGrid(context, settings.opticalQuality, opticalView.isHardwareAccelerated)
    }
    val logo = remember(settings.logoAssetId, documentKey, assetRevision, title) {
        settings.logoAssetId.takeIf { it.isNotBlank() }?.let { DocumentBrandStore.preview(context, it) }
            ?: DocumentBrandStore.imageForDocument(context, documentKey, title, "Logo")
    }
    val visible = credentialVisibleFields(fields, settings.visibleFieldsConfigured, settings.visibleFields)
    val sharePayload = remember(documentKey, holderName, visible) {
        buildString {
            append("OWD-CREDENTIAL|1\n")
            append("DOCUMENT=").append(documentKey).append('\n')
            append("HOLDER=").append(holderName).append('\n')
            visible.filter { it.third.isNotBlank() }.forEach { (key, label, value) ->
                append(key).append('=').append(label).append(':').append(value).append('\n')
            }
        }
    }
    val applicationAppearance = LocalApplicationAppearance.current
    val qrBitmap = remember(sharePayload, applicationAppearance.headerEmblem) {
        runCatching {
            // Używamy dokładnie tego samego zasobu co godło w lewym górnym rogu nagłówka.
            val emblem = BitmapFactory.decodeResource(
                context.resources,
                applicationDrawable(
                    context,
                    applicationAppearance.headerEmblem,
                    R.drawable.file_00000000532082108d561dcd2385f8f9
                )
            )
            val hints = mapOf<EncodeHintType, Any>(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
                EncodeHintType.MARGIN to 2
            )
            val matrix = QRCodeWriter().encode(sharePayload, BarcodeFormat.QR_CODE, 480, 480, hints)
            Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888).also { bitmap ->
                for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
                    bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                }
                if (emblem != null) {
                    val canvas = Canvas(bitmap)
                    // Niewielkie godło (7% szerokości) z białym marginesem ochronnym.
                    // Korekcja H zapewnia większą odporność na uszkodzenia kodu.
                    val emblemSide = matrix.width * 0.07f
                    val padding = matrix.width * 0.018f
                    val boxSide = emblemSide + padding * 2f
                    val left = (matrix.width - boxSide) / 2f
                    val top = (matrix.height - boxSide) / 2f
                    val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.WHITE
                        style = Paint.Style.FILL
                    }
                    canvas.drawRoundRect(
                        RectF(left, top, left + boxSide, top + boxSide),
                        boxSide * 0.14f,
                        boxSide * 0.14f,
                        backgroundPaint
                    )
                    val scale = emblemSide / maxOf(emblem.width, emblem.height).toFloat()
                    val drawWidth = emblem.width * scale
                    val drawHeight = emblem.height * scale
                    val destination = RectF(
                        (matrix.width - drawWidth) / 2f,
                        (matrix.height - drawHeight) / 2f,
                        (matrix.width + drawWidth) / 2f,
                        (matrix.height + drawHeight) / 2f
                    )
                    canvas.drawBitmap(
                        emblem,
                        null,
                        destination,
                        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    )
                    emblem.recycle()
                }
            }
        }.getOrNull()
    }

    Card(
        modifier = Modifier.fillMaxWidth().graphicsLayer {
            // rotationVector łączy żyroskop, akcelerometr i magnetometr, jeśli są dostępne.
            rotationY = if (animationEnabled) (sensorTilt.value.roll * 0.72f + animationRotation + (fallbackRotation?.value ?: 0f))
                else if (motionAllowed && motionEnvironment.resumed) animationRotation else 0f
            rotationX = if (animationEnabled) -sensorTilt.value.pitch * 0.72f else 0f
            translationX = if (animationEnabled) sensorTilt.value.roll * 0.35f * density else 0f
            translationY = if (animationEnabled) sensorTilt.value.pitch * 0.18f * density else 0f
            cameraDistance = 28f * density
        },
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
     
       /* Text(
            text = DEFAULT_PREVIEW_TOP_CAPTION,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelMedium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )*/
        // Granica wzoru graficznego obejmuje kartę wraz z paskiem statusu ważności.
        // Przycisk animacji i trzy okrągłe skróty pozostają poza tą powierzchnią.
        BoxWithConstraints(
            Modifier.fillMaxWidth()
                .aspectRatio(sharedDocumentPreviewAspectRatio(settings.orientation))
                .clip(cardShape)
        ) {
            val cardWidth = maxWidth
            val cardHeight = maxHeight
            val footerHeight = if (horizontal) cardHeight * 0.18f else cardHeight * 0.155f
            val bodyHeight = cardHeight - footerHeight
            val horizontalPadding = (cardWidth * 0.055f).coerceIn(9.dp, 22.dp)
            val verticalPadding = (bodyHeight * 0.045f).coerceIn(8.dp, 18.dp)
            val photoWidth = (cardWidth * if (horizontal) 0.32f else 0.34f).coerceAtLeast(54.dp)
            val photoHeight = (photoWidth * 1.36f).coerceAtMost(bodyHeight * if (horizontal) 0.65f else 0.32f)
            val fieldLabelSize = (cardWidth.value * 0.032f).coerceIn(9f, 13f).sp
            val fieldValueSize = (cardWidth.value * 0.044f).coerceIn(12f, 17f).sp
            val leftColumnWidth = if (horizontal) photoWidth + (cardWidth * 0.045f)
                else maxOf(photoWidth + (cardWidth * 0.045f), 190.dp)
            Box(Modifier.fillMaxSize()) {
                // Awers: jasne, zabezpieczone tło i dwie wyraźne kolumny.
                Box(
                    Modifier.fillMaxWidth().height(bodyHeight)
                ) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant))
                    if (settings.showBackground && background != null) {
                        Image(
                            background.asImageBitmap(),
                            contentDescription = "Tło dokumentu",
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                // Najgłębsza warstwa: porusza się najmniej i skaluje,
                                // aby przy wychyleniu nie odsłaniać krawędzi karty.
                                translationX = if (animationEnabled) -sensorTilt.value.roll * 0.20f * density else 0f
                                translationY = if (animationEnabled) sensorTilt.value.pitch * 0.16f * density else 0f
                                scaleX = if (animationEnabled) 1.045f else 1f
                                scaleY = if (animationEnabled) 1.045f else 1f
                            },
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            alpha = 0.88f,
                            colorFilter = credentialImageColorFilter(settings.backgroundImageFilter)
                        )
                    }
                    if (animationEnabled && settings.showBackground && background != null) {
                        // Relief jest liczony z jasności rzeczywistego obrazu tła.
                        CredentialBumpMapLayer(
                            bitmap = bumpMapBitmap ?: background,
                            strength = settings.bumpMapStrength,
                            pitch = sensorTilt.value.pitch,
                            roll = sensorTilt.value.roll,
                            profile = settings.opticalProfileId,
                                                bitDepth = settings.bumpMapBitDepth,
                            columns = opticalGrid.first,
                            rows = opticalGrid.second,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (animationEnabled) {
                        // Trzy półprzezroczyste znaki wodne pracują na odrębnych płaszczyznach.
                        CredentialWatermarkLayer(
                            text = "WZÓR • ${title.uppercase()}",
                            pitch = sensorTilt.value.pitch, roll = sensorTilt.value.roll, depth = 0.18f,
                            phaseOffset = 0.0f, speedFactor = 0.68f,
                            opacity = 0.075f, textScale = 0.82f
                        )
                        CredentialWatermarkLayer(
                            text = "OWD • ${documentKey.uppercase()}",
                            pitch = sensorTilt.value.pitch, roll = sensorTilt.value.roll, depth = 0.48f,
                            phaseOffset = 0.37f, speedFactor = 1.0f,
                            opacity = 0.095f, textScale = 1.0f
                        )
                        CredentialWatermarkLayer(
                            text = "DOKUMENT • ${title.uppercase()}",
                            pitch = sensorTilt.value.pitch, roll = sensorTilt.value.roll, depth = 0.78f,
                            phaseOffset = 0.71f, speedFactor = 1.32f,
                            opacity = 0.055f, textScale = 1.18f
                        )
                        if (watermarkOpticalBitmap != null && settings.watermarkBumpStrength > 0f) {
                            CredentialBumpMapLayer(
                                bitmap = watermarkOpticalBitmap, strength = settings.watermarkBumpStrength,
                                                raylight = false,
                                pitch = sensorTilt.value.pitch, roll = sensorTilt.value.roll, profile = settings.opticalProfileId,
                                columns = opticalGrid.first, rows = opticalGrid.second,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    if (animationEnabled && settings.showHologram && settings.hologramAssetId.isNotBlank()) {
                        // Cień hologramu trafia na tło i porusza się niezależnie od samej grafiki.
                        CredentialCastShadowLayer(
                            pitch = sensorTilt.value.pitch, roll = sensorTilt.value.roll, depth = 0.92f,
                            centerX = 0.82f, centerY = 0.78f,
                            widthFraction = 0.25f, heightFraction = 0.13f
                        )
                    }
                    if (settings.showHologram && settings.hologramAssetId.isNotBlank()) {
                        Box(
                            Modifier.align(Alignment.BottomEnd)
                                .offset(x = settings.hologramOffsetX.dp, y = settings.hologramOffsetY.dp)
                                .size((cardWidth * 0.22f * settings.hologramScale).coerceIn(42.dp, 112.dp))
                                .graphicsLayer {
                                    translationX = if (animationEnabled) sensorTilt.value.roll * 0.72f * density else 0f
                                    translationY = if (animationEnabled) -sensorTilt.value.pitch * 0.62f * density else 0f
                                    scaleX = if (animationEnabled) 1.035f else 1f
                                    scaleY = if (animationEnabled) 1.035f else 1f
                                    alpha = settings.hologramAlpha.coerceIn(0f, 1f)
                                }
                        ) {
                            AnimatedHologram(
                                assetId = settings.hologramAssetId,
                                modifier = Modifier.fillMaxSize(),
                                play = animationEnabled,
                                 imageFilter = settings.hologramImageFilter
                            )
                            if (animationEnabled && hologramOpticalBitmap != null && settings.hologramBumpStrength > 0f) {
                                CredentialBumpMapLayer(
                                    bitmap = hologramOpticalBitmap, strength = settings.hologramBumpStrength,
                                                raylight = false,
                                    pitch = sensorTilt.value.pitch, roll = sensorTilt.value.roll, profile = settings.opticalProfileId,
                                    columns = opticalGrid.first, rows = opticalGrid.second,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                    if (animationEnabled) {
                        // Cienie kontaktowe osobnych płaszczyzn: fotografia, godło, logo i hologram.
                        CredentialCastShadowLayer(
                            pitch = sensorTilt.value.pitch, roll = sensorTilt.value.roll, depth = 0.70f,
                            centerX = 0.25f, centerY = 0.43f,
                            widthFraction = 0.24f, heightFraction = 0.34f
                        )
                        CredentialCastShadowLayer(
                            pitch = sensorTilt.value.pitch, roll = sensorTilt.value.roll, depth = 0.58f,
                            centerX = 0.50f, centerY = 0.37f,
                            widthFraction = 0.26f, heightFraction = 0.30f
                        )
                        CredentialCastShadowLayer(
                            pitch = sensorTilt.value.pitch, roll = sensorTilt.value.roll, depth = 0.82f,
                            centerX = 0.88f, centerY = 0.20f,
                            widthFraction = 0.12f, heightFraction = 0.14f
                        )
                    }
                    Row(
                        Modifier.fillMaxSize().graphicsLayer {
                            // Warstwa zdjęcia, godła, logo i danych ma średnią głębię.
                            translationX = if (animationEnabled) sensorTilt.value.roll * 0.42f * density else 0f
                            translationY = if (animationEnabled) -sensorTilt.value.pitch * 0.36f * density else 0f
                        }.padding(
                            horizontal = horizontalPadding,
                            vertical = verticalPadding
                        ),
                        horizontalArrangement = Arrangement.spacedBy((cardWidth * 0.035f).coerceIn(7.dp, 13.dp)),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            Modifier.width(leftColumnWidth).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy((cardWidth * 0.05f).coerceIn(14.dp, 20.dp)),
                            horizontalAlignment = Alignment.Start
                        ) {
                            if (settings.showPhoto) {
                                val photoFrameShape = androidx.compose.foundation.shape.RoundedCornerShape(9.dp)
                                Box(
                                    Modifier.width(photoWidth)
                                        .height(photoHeight.coerceAtMost(bodyHeight * 0.65f))
                                        .graphicsLayer {
                                            // Fotografia jest osobną, lekko wypukłą płaszczyzną.
                                            translationX = if (animationEnabled) sensorTilt.value.roll * 0.34f * density else 0f
                                            translationY = if (animationEnabled) -sensorTilt.value.pitch * 0.30f * density else 0f
                                            rotationY = if (animationEnabled) sensorTilt.value.roll * 0.10f else 0f
                                            rotationX = if (animationEnabled) -sensorTilt.value.pitch * 0.10f else 0f
                                            cameraDistance = 36f * density
                                            scaleX = if (animationEnabled) 1.012f else 1f
                                            scaleY = if (animationEnabled) 1.012f else 1f
                                        }
                                        .shadow(4.dp, photoFrameShape)
                                        .clip(photoFrameShape)
                                        .background(
                                            androidx.compose.ui.graphics.Brush.linearGradient(
                                                listOf(
                                                    Color(0xFFFFFFFF),
                                                    Color(0xFFE5E5E5),
                                                    Color(0xFFB8B8B8),
                                                    Color(0xFFF5F5F5),
                                                    Color(0xFF9E9E9E)
                                                )
                                            )
                                        )
                                        .padding(3.dp)
                                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
                                        .background(Color(0xFFE9E6E1)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (photo != null) {
                                        Image(
                                            photo.asImageBitmap(),
                                            contentDescription = "Fotografia posiadacza",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                            colorFilter = photoFilter
                                        )
                                        if (animationEnabled && photoOpticalBitmap != null && settings.photoBumpStrength > 0f) {
                                            CredentialBumpMapLayer(
                                                bitmap = photoOpticalBitmap, strength = settings.photoBumpStrength,
                                                raylight = false,
                                                pitch = sensorTilt.value.pitch, roll = sensorTilt.value.roll, profile = settings.opticalProfileId,
                                                columns = opticalGrid.first, rows = opticalGrid.second,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    } else {
                                        Text("FOTOGRAFIA", fontSize = fieldLabelSize, color = Color(0xFF59616A))
                                    }
                                }
                            }
                            Box(Modifier.graphicsLayer {
                                // Godło i flaga tworzą płaszczyznę pośrednią.
                                translationX = if (animationEnabled) sensorTilt.value.roll * 0.27f * density else 0f
                                translationY = if (animationEnabled) -sensorTilt.value.pitch * 0.24f * density else 0f
                                rotationY = if (animationEnabled) sensorTilt.value.roll * 0.075f else 0f
                                rotationX = if (animationEnabled) -sensorTilt.value.pitch * 0.075f else 0f
                                cameraDistance = 40f * density
                            }) {
                                LegitimacyHeraldry(
                                    settings = settings,
                                    documentKey = documentKey,
                                    vertical = !horizontal,
                                    assetRevision = assetRevision,
                                    title = title
                                )
                                if (animationEnabled && crestOpticalBitmap != null && settings.crestBumpStrength > 0f) {
                                    CredentialBumpMapLayer(
                                        bitmap = crestOpticalBitmap, strength = settings.crestBumpStrength,
                                                raylight = false,
                                        pitch = sensorTilt.value.pitch, roll = sensorTilt.value.roll, profile = settings.opticalProfileId,
                                        columns = opticalGrid.first, rows = opticalGrid.second,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }

                        Column(
                            Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy((cardWidth * 0.018f).coerceIn(4.dp, 8.dp))
                        ) {
                            if (settings.showLogo && logo != null) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    Box(Modifier.size((cardWidth * 0.10f).coerceIn(26.dp, 38.dp)).graphicsLayer {
                                                translationX = if (animationEnabled) sensorTilt.value.roll * 0.48f * density else 0f
                                                translationY = if (animationEnabled) -sensorTilt.value.pitch * 0.40f * density else 0f
                                                rotationY = if (animationEnabled) sensorTilt.value.roll * 0.12f else 0f
                                                rotationX = if (animationEnabled) -sensorTilt.value.pitch * 0.12f else 0f
                                                cameraDistance = 32f * density
                                    }) {
                                        Image(
                                            logo.asImageBitmap(),
                                            contentDescription = "Logo wystawcy",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                            colorFilter = credentialImageColorFilter(settings.logoImageFilter)
                                        )
                                        if (animationEnabled && logoOpticalBitmap != null && settings.logoBumpStrength > 0f) {
                                            CredentialBumpMapLayer(
                                                bitmap = logoOpticalBitmap, strength = settings.logoBumpStrength,
                                                raylight = false,
                                                pitch = sensorTilt.value.pitch, roll = sensorTilt.value.roll, profile = settings.opticalProfileId,
                                                columns = opticalGrid.first, rows = opticalGrid.second,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }
                            if (horizontal) {
                                Row(
                                    Modifier.fillMaxWidth().weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(
                                        Modifier.weight(1f).verticalScroll(rememberScrollState()).graphicsLayer {
                                            translationX = if (animationEnabled) sensorTilt.value.roll * 0.19f * density else 0f
                                            translationY = if (animationEnabled) -sensorTilt.value.pitch * 0.17f * density else 0f
                                            cameraDistance = 48f * density
                                        },
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        visible.filterIndexed { index, _ -> index % 2 == 0 }.forEach {
                                            CredentialFieldValue(it, fieldLabelSize, fieldValueSize, settings)
                                        }
                                    }
                                    Column(
                                        Modifier.weight(1f).verticalScroll(rememberScrollState()).graphicsLayer {
                                            translationX = if (animationEnabled) sensorTilt.value.roll * 0.22f * density else 0f
                                            translationY = if (animationEnabled) -sensorTilt.value.pitch * 0.19f * density else 0f
                                            cameraDistance = 48f * density
                                        },
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        visible.filterIndexed { index, _ -> index % 2 == 1 }.forEach {
                                            CredentialFieldValue(it, fieldLabelSize, fieldValueSize, settings)
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                                        .graphicsLayer {
                                            translationX = if (animationEnabled) sensorTilt.value.roll * 0.20f * density else 0f
                                            translationY = if (animationEnabled) -sensorTilt.value.pitch * 0.18f * density else 0f
                                            cameraDistance = 48f * density
                                        },
                                    verticalArrangement = Arrangement.spacedBy((cardWidth * 0.018f).coerceIn(4.dp, 8.dp))
                                ) {
                                    visible.forEach {
                                        CredentialFieldValue(it, fieldLabelSize, fieldValueSize, settings)
                                    }
                                }
                            }
                        }
                    }
                }

                // Pasek statusu stanowi integralną część karty.
                val statusColor = when (validity) {
                    true -> Color(0xFF43D65F)
                    false -> Color(0xFFFF6B6B)
                    null -> Color(0xFFFFC857)
                }
                val statusLabel = localPreviewValidityLabel(validity)
                Row(
                    Modifier.align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(footerHeight)
                        .graphicsLayer {
                            // Pasek statusu ma własną paralaksę, niezależną od treści.
                            translationX = if (animationEnabled) sensorTilt.value.roll * 0.16f * density else 0f
                            translationY = if (animationEnabled) -sensorTilt.value.pitch * 0.12f * density else 0f
                        }
                        .background(Color(0xFF414047))
                        .padding(horizontal = horizontalPadding, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = when (validity) {
                            true -> Icons.Filled.CheckCircle
                            false -> Icons.Filled.Error
                            null -> Icons.Filled.Info
                        },
                        contentDescription = statusLabel,
                        tint = statusColor,
                        modifier = Modifier.size((cardWidth * 0.052f).coerceIn(22.dp, 30.dp))
                    )
                    Text(
                        statusLabel,
                        fontSize = (cardWidth.value * 0.030f).coerceIn(12f, 16f).sp,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.weight(1f))
                }
                if (animationEnabled) {
                    CredentialEdgeRimLayer(
                        pitch = sensorTilt.value.pitch,
                        roll = sensorTilt.value.roll,
                        modifier = Modifier.fillMaxSize()
                    )
                    CredentialSpecularLayer(
                        pitch = sensorTilt.value.pitch,
                        roll = sensorTilt.value.roll,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        Text(
            "Podgląd lokalny — nie stanowi dokumentu urzędowego.",
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodySmall,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        LocalCredentialPreviewNotice()
        PreviewMotionControls(
            animationEnabled = animationEnabled,
            sensorActive = motionSensorActive,
            onToggle = { if (motionAllowed && motionEnvironment.readAvailable && motionEnvironment.resumed) animationRequested = !animationRequested },
            modifier = Modifier.align(Alignment.CenterHorizontally),
            motionAllowed = motionAllowed,
            readAvailable = motionEnvironment.readAvailable,
            resumed = motionEnvironment.resumed
        )
        Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Top
            ) {
                CredentialRoundAction(
                    label = "Udostępnij\nkod QR",
                    icon = {
                        androidx.compose.foundation.Canvas(Modifier.size(30.dp)) {
                            val c = Color(0xFFB9E9FF)
                            val w = 2.2.dp.toPx()
                            val a = size.minDimension * 0.28f
                            val p = 2.dp.toPx()
                            // Narożniki ramki skanowania i ptaszek w jej środku.
                            drawLine(c, androidx.compose.ui.geometry.Offset(p,p), androidx.compose.ui.geometry.Offset(p+a,p), w)
                            drawLine(c, androidx.compose.ui.geometry.Offset(p,p), androidx.compose.ui.geometry.Offset(p,p+a), w)
                            drawLine(c, androidx.compose.ui.geometry.Offset(size.width-p-a,p), androidx.compose.ui.geometry.Offset(size.width-p,p), w)
                            drawLine(c, androidx.compose.ui.geometry.Offset(size.width-p,p), androidx.compose.ui.geometry.Offset(size.width-p,p+a), w)
                            drawLine(c, androidx.compose.ui.geometry.Offset(p,size.height-p-a), androidx.compose.ui.geometry.Offset(p,size.height-p), w)
                            drawLine(c, androidx.compose.ui.geometry.Offset(p,size.height-p), androidx.compose.ui.geometry.Offset(p+a,size.height-p), w)
                            drawLine(c, androidx.compose.ui.geometry.Offset(size.width-p-a,size.height-p), androidx.compose.ui.geometry.Offset(size.width-p,size.height-p), w)
                            drawLine(c, androidx.compose.ui.geometry.Offset(size.width-p,size.height-p-a), androidx.compose.ui.geometry.Offset(size.width-p,size.height-p), w)
                            val check = androidx.compose.ui.graphics.Path().apply {
                                moveTo(size.width*0.29f, size.height*0.52f)
                                lineTo(size.width*0.44f, size.height*0.67f)
                                lineTo(size.width*0.73f, size.height*0.35f)
                            }
                            drawPath(check, c, style = androidx.compose.ui.graphics.drawscope.Stroke(
                                width = 2.8.dp.toPx(),
                                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                join = androidx.compose.ui.graphics.StrokeJoin.Round
                            ))
                        }
                    },
                    onClick = { showQr = true }
                )
                CredentialRoundAction(
                    label = "Dane\ndokumentu",
                    icon = {
                        androidx.compose.foundation.Canvas(Modifier.size(width = 36.dp, height = 25.dp)) {
                            val cardBrush = Brush.horizontalGradient(
                                listOf(Color(0xFFE8A8E8), Color(0xFFD8A5F2), Color(0xFFB6B8F5))
                            )
                            drawRoundRect(
                                brush = cardBrush,
                                topLeft = androidx.compose.ui.geometry.Offset(1.dp.toPx(), 2.dp.toPx()),
                                size = androidx.compose.ui.geometry.Size(size.width - 2.dp.toPx(), size.height - 4.dp.toPx()),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
                            )
                            // Złota kropka wewnątrz karty, przy lewym górnym rogu.
                            drawCircle(
                                color = Color(0xFFFFD45A),
                                radius = 2.3.dp.toPx(),
                                center = androidx.compose.ui.geometry.Offset(6.dp.toPx(), 7.dp.toPx())
                            )
                        }
                    },
                    onClick = { showIdentityDetails = true }
                )
                CredentialRoundAction(
                    label = "Opcje\ndodatkowe",
                    icon = { Icon(Icons.Filled.MoreVert, contentDescription = null, tint = Color(0xFFB9E9FF), modifier = Modifier.size(29.dp)) },
                    onClick = { showShortcuts = true }
                )
        }
    }
    if (showQr) {
        AlertDialog(
            onDismissRequest = { showQr = false },
            title = { Text("Kod QR danych legitymacji") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (qrBitmap != null) {
                        Image(qrBitmap.asImageBitmap(), contentDescription = "Kod QR zawierający dane legitymacji",
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f))
                    } else {
                        Text("Nie udało się utworzyć kodu QR. Ogranicz liczbę lub długość pól dokumentu.")
                    }
                    Text("Kod zawiera widoczne dane tej legitymacji i można go odczytać zgodnym skanerem QR. To lokalny zapis danych, a nie urzędowe potwierdzenie dokumentu.",
                        style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Row {
                    TextButton(onClick = {
                        runCatching {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, title)
                                putExtra(Intent.EXTRA_TEXT, sharePayload)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Udostępnij dane kodu QR"))
                        }
                    }) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Udostępnij")
                    }
                    TextButton(onClick = { showQr = false }) { Text("Zamknij") }
                }
            }
        )
    }
    if (showIdentityDetails) {
        AlertDialog(
            onDismissRequest = { showIdentityDetails = false },
            title = { Text("Dane dokumentu") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    visible.forEach { (_, label, value) ->
                        if (value.isNotBlank()) {
                            Text(label, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(value, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showIdentityDetails = false }) { Text("Zamknij") } }
        )
    }
    if (showShortcuts) {
        AlertDialog(
            onDismissRequest = { showShortcuts = false },
            title = { Text("Pozostałe skróty") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        showShortcuts = false
                        runCatching {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, title)
                                putExtra(Intent.EXTRA_TEXT, sharePayload)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Udostępnij dane legitymacji"))
                        }
                    }) { Icon(Icons.Filled.Share, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Udostępnij dane") }
                    TextButton(onClick = { showShortcuts = false; showInfo = true }) {
                        Icon(Icons.Filled.Info, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Informacje o dokumencie")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showShortcuts = false }) { Text("Zamknij") } }
        )
    }
    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            title = { Text("Informacje o legitymacji") },
            text = {
                Text("Status ważności jest wyliczany lokalnie z wprowadzonych danych i terminu ważności. Kod QR oraz udostępniany opis zawierają dane zapisane w tej aplikacji; same w sobie nie potwierdzają autentyczności ani umocowania wystawcy.")
            },
            confirmButton = { TextButton(onClick = { showInfo = false }) { Text("Rozumiem") } }
        )
    }
}

@Composable
private fun CredentialRoundAction(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier.width(104.dp).clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            Modifier.size(66.dp).clip(androidx.compose.foundation.shape.CircleShape)
                .background(Color(0xFF747780)),
            contentAlignment = Alignment.Center
        ) { icon() }
        Text(label, color = MaterialTheme.colorScheme.onSurface,
            fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

private fun localPreviewValidityLabel(valid: Boolean?): String = when (valid) {
    true -> "Podgląd lokalny: data ważności nie upłynęła"
    false -> "Podgląd lokalny: data ważności upłynęła"
    null -> "Podgląd lokalny: brak danych o ważności"
}

@Composable
internal fun CredentialValidityTile(valid: Boolean?) {
    val label = localPreviewValidityLabel(valid)
    val tint = when (valid) {
        true -> Color(0xFF238548)
        false -> Color(0xFFB3261E)
        null -> Color(0xFF9A6700)
    }
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = when (valid) {
                    true -> Icons.Filled.CheckCircle
                    false -> Icons.Filled.Error
                    null -> Icons.Filled.Info
                },
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(30.dp)
            )
            Text(label, fontSize = 15.sp, color = tint, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CredentialWatermarkLayer(
    text: String,
    pitch: Float,
    roll: Float,
    depth: Float,
    phaseOffset: Float,
    speedFactor: Float,
    opacity: Float,
    textScale: Float
) {
    var phase by remember(text) { mutableFloatStateOf(0f) }
    LaunchedEffect(text) {
        while (true) {
            withFrameNanos { frameTime ->
                phase = ((frameTime / 1_000_000_000f + phaseOffset) % 8f) / 8f
            }
        }
    }
    ComposeCanvas(
        Modifier.fillMaxSize().graphicsLayer {
            // Każda płaszczyzna ma inną głębokość i własny kierunek paralaksy.
            translationX = roll * (0.12f + depth * 0.42f) * density
            translationY = -pitch * (0.10f + depth * 0.34f) * density
            rotationX = -pitch * depth * 0.055f
            rotationY = roll * depth * 0.055f
            rotationZ = (roll * 0.025f - pitch * 0.012f) * depth
            cameraDistance = 32f * density
            scaleX = 1.025f + depth * 0.012f
            scaleY = 1.025f + depth * 0.012f
        }
    ) {
        val canvas = drawContext.canvas.nativeCanvas
        val save = canvas.save()
        canvas.rotate(-24f + depth * 3f, size.width / 2f, size.height / 2f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            alpha = (opacity.coerceIn(0f, 0.18f) * 255f).toInt()
            textSize = (size.width * 0.035f * textScale).coerceIn(8f, 19f)
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val stepX = (size.width * 0.62f).coerceAtLeast(120f)
        val stepY = (size.height * 0.28f).coerceAtLeast(48f)
        val drift = phase * stepX * speedFactor
        var row = -2
        var y = -size.height
        while (y < size.height * 2f) {
            var x = -stepX * 2f - drift + if (row % 2 == 0) 0f else stepX * 0.42f
            while (x < size.width * 2f) {
                canvas.drawText(text.take(72), x, y, paint)
                x += stepX
            }
            y += stepY
            row++
        }
        canvas.restoreToCount(save)
    }
}

private data class CredentialOpticalMaps(
    val heights: FloatArray,
    val normals: FloatArray,
    val gloss: FloatArray
)

private fun credentialOpticalGrid(context: Context, preference: String, hardwareAccelerated: Boolean): Pair<Int, Int> {
    // Gęstsza siatka zwiększa rozdzielczość pochodnych Sobela na urządzeniach
    // korzystających ze ścieżki CPU. Shader GPU próbuje bezpośrednio źródłową bitmapę.
    if (preference == "performance" || !hardwareAccelerated) return 48 to 72
    if (preference == "balanced") return 96 to 144
    if (preference == "quality") return 160 to 240
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val lowRam = activityManager?.isLowRamDevice == true || (activityManager?.memoryClass ?: 128) < 192
    val refreshRate = if (Build.VERSION.SDK_INT >= 30) {
        context.display?.refreshRate ?: 60f
    } else {
        @Suppress("DEPRECATION")
        (context.getSystemService(Context.WINDOW_SERVICE) as? android.view.WindowManager)?.defaultDisplay?.refreshRate ?: 60f
    }
    return if (lowRam || refreshRate < 55f) 48 to 72 else 96 to 144
}

private fun credentialTextReliefBitmap(text: String): android.graphics.Bitmap =
    android.graphics.Bitmap.createBitmap(1024, 256, android.graphics.Bitmap.Config.ARGB_8888).also { bitmap ->
        val canvas = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = 72f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        canvas.drawText(text.take(48), 512f, 150f, paint)
    }

private fun credentialBumpMapBitmap(
    context: Context,
    assetId: String,
    fallback: android.graphics.Bitmap?
): android.graphics.Bitmap? {
    if (assetId.isBlank()) return fallback
    val asset = DocumentBrandStore.list(context).firstOrNull { it.id == assetId } ?: return fallback
    if (asset.file.startsWith("resource:")) {
        val resourceName = asset.file.removePrefix("resource:")
        val resourceId = context.resources.getIdentifier(resourceName, "drawable", context.packageName)
        if (resourceId == 0) return fallback
        return runCatching {
            val drawable = context.getDrawable(resourceId) ?: return fallback
            val side = 512
            android.graphics.Bitmap.createBitmap(side, side, android.graphics.Bitmap.Config.ARGB_8888).also { bitmap ->
                drawable.setBounds(0, 0, side, side)
                drawable.draw(android.graphics.Canvas(bitmap))
            }
        }.getOrElse { fallback }
    }
    val bytes = DocumentBrandStore.fileBytes(context, assetId, asset) ?: return fallback
    val isSvg = asset.mimeType.equals("image/svg+xml", true) ||
        asset.file.endsWith(".svg", true) ||
        bytes.toString(Charsets.UTF_8).contains("<svg", ignoreCase = true)
    if (!isSvg) {
        return android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: fallback
    }
    return runCatching {
        require(SvgSafetyValidator.looksLikeSvg(bytes)) { "Wybrany zasób nie jest poprawnym SVG." }
        SvgSafetyValidator.validate(bytes)
        val svg = com.caverock.androidsvg.SVG.getFromString(bytes.toString(Charsets.UTF_8))
        val side = 512
        android.graphics.Bitmap.createBitmap(side, side, android.graphics.Bitmap.Config.ARGB_8888).also { bitmap ->
            val canvas = android.graphics.Canvas(bitmap)
            canvas.drawColor(android.graphics.Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
            svg.renderToCanvas(canvas, android.graphics.RectF(0f, 0f, side.toFloat(), side.toFloat()))
        }
    }.getOrElse { fallback }
}

@Composable
private fun CredentialEdgeRimLayer(
    pitch: Float,
    roll: Float,
    modifier: Modifier = Modifier
) {
    ComposeCanvas(modifier.graphicsLayer {
        translationX = roll * 0.08f * density
        translationY = -pitch * 0.08f * density
    }) {
        val verticalLight = (0.5f - pitch / 48f).coerceIn(0f, 1f)
        val horizontalLight = (0.5f + roll / 48f).coerceIn(0f, 1f)
        val edgeAlpha = (0.035f + (kotlin.math.abs(pitch) + kotlin.math.abs(roll)) * 0.0018f)
            .coerceIn(0.035f, 0.105f)
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = edgeAlpha * (0.55f + verticalLight)),
                    Color(0xFF9EDFFF).copy(alpha = edgeAlpha * 0.18f),
                    Color.Transparent
                ),
                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                end = androidx.compose.ui.geometry.Offset(size.width, size.height * 0.22f)
            )
        )
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFB9E9FF).copy(alpha = edgeAlpha * (0.35f + horizontalLight)),
                    Color.Transparent
                ),
                start = androidx.compose.ui.geometry.Offset(0f, size.height * 0.35f),
                end = androidx.compose.ui.geometry.Offset(size.width, size.height * 0.65f)
            )
        )
        val stroke = (size.minDimension * 0.0032f).coerceIn(0.7f, 1.5f)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = edgeAlpha),
                    Color.Transparent,
                    Color(0xFF8BDFFF).copy(alpha = edgeAlpha * 0.75f)
                ),
                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                end = androidx.compose.ui.geometry.Offset(size.width, size.height)
            ),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx())
        )
    }
}

private const val CREDENTIAL_OPTICAL_AGSL = """
uniform shader source;
uniform float2 resolution;
uniform float2 mapStep;
uniform float2 lightDir;
uniform float2 tilt;
uniform float time;
uniform float strength;
uniform float profile;
uniform float bitDepth;

float rawHeightAt(float2 p) {
    half4 c = source.eval(p);
    float alpha = float(c.a);
    // BitmapShader zwraca kanały RGB z premultiplikowanym alfa.
    float3 straightRgb = float3(c.r, c.g, c.b) / max(alpha, 0.001);
    float luminance = dot(straightRgb, float3(0.2126, 0.7152, 0.0722));
    float levels = exp2(clamp(bitDepth, 4.0, 8.0)) - 1.0;
    luminance = floor(clamp(luminance, 0.0, 1.0) * levels + 0.5) / levels;
    return alpha * (0.22 + clamp(luminance, 0.0, 1.0) * 0.78);
}

// Ten sam filtr Gaussa 3x3 co w ścieżce CPU: wygładza krawędzie
// i zapobiega ostrym skokom wysokości pomiędzy sąsiednimi pikselami.
float heightAt(float2 p) {
    float2 dx = float2(mapStep.x, 0.0);
    float2 dy = float2(0.0, mapStep.y);
    return (
        rawHeightAt(p - dx - dy) + 2.0 * rawHeightAt(p - dy) + rawHeightAt(p + dx - dy) +
        2.0 * rawHeightAt(p - dx) + 4.0 * rawHeightAt(p) + 2.0 * rawHeightAt(p + dx) +
        rawHeightAt(p - dx + dy) + 2.0 * rawHeightAt(p + dy) + rawHeightAt(p + dx + dy)
    ) / 16.0;
}

half4 main(float2 p) {
    float2 dx = float2(mapStep.x, 0.0);
    float2 dy = float2(0.0, mapStep.y);
    float h00 = heightAt(p - dx - dy);
    float h10 = heightAt(p - dy);
    float h20 = heightAt(p + dx - dy);
    float h01 = heightAt(p - dx);
    float h21 = heightAt(p + dx);
    float h02 = heightAt(p - dx + dy);
    float h12 = heightAt(p + dy);
    float h22 = heightAt(p + dx + dy);

    float gx = -h00 + h20 - 2.0 * h01 + 2.0 * h21 - h02 + h22;
    float gy = -h00 - 2.0 * h10 - h20 + h02 + 2.0 * h12 + h22;
    float3 normal = normalize(float3(-gx * 1.8 * strength, -gy * 1.8 * strength, 1.0));
    float3 light = normalize(float3(lightDir.x, lightDir.y, 0.82));
    float3 view = normalize(float3(tilt.y * 0.65, -tilt.x * 0.65, 1.0));
    float3 halfway = normalize(light + view);
    float diffuse = max(dot(normal, light), 0.0);

    half4 center = source.eval(p);
    float centerAlpha = float(center.a);
    float3 centerRgb = float3(center.r, center.g, center.b) / max(centerAlpha, 0.001);
    float centerLuma = clamp(dot(centerRgb, float3(0.2126, 0.7152, 0.0722)), 0.0, 1.0);
    float gloss = centerAlpha * (0.18 + centerLuma * 0.82);
    float shininess = profile < 0.5 ? 8.0 : (profile > 1.5 ? 48.0 : 24.0);
    float specular = diffuse > 0.0 ? pow(max(dot(normal, halfway), 0.0), shininess) * gloss : 0.0;
    float fresnel = pow(1.0 - clamp(dot(normal, view), 0.0, 1.0), 5.0);
    float phase = dot(p / resolution, float2(2.4, 1.7)) + time * 6.2831853;
    float interference = 0.5 + 0.5 * sin(phase * 18.0 + (normal.x + normal.y) * 3.0);

    float gain = profile < 0.5 ? 0.45 : (profile > 2.5 ? 1.55 : (profile > 1.5 ? 1.30 : 1.0));
    float alpha = clamp((diffuse * 0.035 + specular * 0.18 + fresnel * 0.22) * gain, 0.0, 0.30);
    float3 neutral = float3(0.72, 0.88, 1.0);
    float3 spectral = float3(
        0.72 + 0.22 * sin(phase * 6.0),
        0.78 + 0.18 * sin(phase * 6.0 + 2.1),
        0.92 + 0.08 * sin(phase * 6.0 + 4.2)
    );
    float3 tint = profile > 2.5 ? mix(neutral, spectral, 0.35 + interference * 0.45) : neutral;
    float finalAlpha = alpha * centerAlpha * (profile > 2.5 ? (0.78 + interference * 0.22) : 1.0);
    // AGSL zwraca kolor z premultiplikowanym kanałem alfa, zgodnie z kompozycją Android Canvas.
    return half4(half3(tint * finalAlpha), half(finalAlpha));
}
""";

@Composable
private fun CredentialBumpMapLayer(
    bitmap: android.graphics.Bitmap,
    strength: Float = 1f,
    pitch: Float,
    roll: Float,
    profile: String = "balanced",
    bitDepth: Int = 8,
    columns: Int = 48,
    rows: Int = 72,
    raylight: Boolean = true,
    modifier: Modifier = Modifier
) {
    // RuntimeShader wymaga renderowania sprzętowego. W podglądach,
    // testach i oknach używających software Canvas pozostaje ścieżka Compose.
    val hardwareAccelerated = androidx.compose.ui.platform.LocalView.current.isHardwareAccelerated
    val gpuShader = remember(bitmap, hardwareAccelerated) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && hardwareAccelerated) {
            runCatching { android.graphics.RuntimeShader(CREDENTIAL_OPTICAL_AGSL) }.getOrNull()
        } else null
    }
    if (gpuShader != null) {
        CredentialGpuOpticalLayer(
            bitmap = bitmap, shader = gpuShader, strength = strength, pitch = pitch, roll = roll,
            profile = profile, bitDepth = bitDepth, columns = columns, raylight = raylight, modifier = modifier
        )
        return
    }
    // Zgodnościowy wariant Compose pozostaje dostępny dla Androida 8–12 i shaderów niedostępnych.
    val opticalMaps = remember(bitmap, strength, columns, rows, bitDepth) {
        val heights = FloatArray(columns * rows)
        val normals = FloatArray(columns * rows * 2)
        val gloss = FloatArray(columns * rows)
        fun luminance(x: Int, y: Int): Float {
            val px = x.coerceIn(0, bitmap.width - 1)
            val py = y.coerceIn(0, bitmap.height - 1)
            val pixel = bitmap.getPixel(px, py)
            val red = android.graphics.Color.red(pixel) / 255f
            val green = android.graphics.Color.green(pixel) / 255f
            val blue = android.graphics.Color.blue(pixel) / 255f
            val luminance = red * 0.2126f + green * 0.7152f + blue * 0.0722f
            val alpha = android.graphics.Color.alpha(pixel) / 255f
            // W SVG przezroczystość wyznacza obrys, a jasność wnętrza — wysokość reliefu.
            val quantized = CredentialReliefMap.quantizeLuminance(luminance, bitDepth)
            return alpha * (0.22f + quantized * 0.78f)
        }
        for (y in 0 until rows) {
            for (x in 0 until columns) {
                val px = ((x + 0.5f) / columns * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
                val py = ((y + 0.5f) / rows * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
                val sample = y * columns + x
                heights[sample] = luminance(px, py)
                // Mapa połysku jest osobnym kanałem i nie zależy od pochodnych wysokości.
                val sourcePixel = bitmap.getPixel(px, py)
                val sourceAlpha = android.graphics.Color.alpha(sourcePixel) / 255f
                val sourceLuma = (android.graphics.Color.red(sourcePixel) * 0.2126f +
                    android.graphics.Color.green(sourcePixel) * 0.7152f +
                    android.graphics.Color.blue(sourcePixel) * 0.0722f) / 255f
                gloss[sample] = (sourceAlpha * (0.18f + sourceLuma * 0.82f)).coerceIn(0f, 1f)
            }
        }
        // Wygładzenie Gaussa usuwa schodki pikseli i stabilizuje cienie na krawędziach.
        val smoothedHeights = CredentialReliefMap.gaussianSmooth(heights, columns, rows)
        fun heightAt(x: Int, y: Int): Float =
            smoothedHeights[y.coerceIn(0, rows - 1) * columns + x.coerceIn(0, columns - 1)]
        // Drugi przebieg Sobela pracuje już na niezależnej, pełnej siatce mapy wysokości.
        for (y in 0 until rows) {
            for (x in 0 until columns) {
                val gx = -heightAt(x - 1, y - 1) + heightAt(x + 1, y - 1) -
                    2f * heightAt(x - 1, y) + 2f * heightAt(x + 1, y) -
                    heightAt(x - 1, y + 1) + heightAt(x + 1, y + 1)
                val gy = -heightAt(x - 1, y - 1) - 2f * heightAt(x, y - 1) -
                    heightAt(x + 1, y - 1) + heightAt(x - 1, y + 1) +
                    2f * heightAt(x, y + 1) + heightAt(x + 1, y + 1)
                val normalIndex = (y * columns + x) * 2
                normals[normalIndex] = (-gx * 1.8f * strength).coerceIn(-1.4f, 1.4f)
                normals[normalIndex + 1] = (-gy * 1.8f * strength).coerceIn(-1.4f, 1.4f)
            }
        }
        CredentialOpticalMaps(heights = smoothedHeights, normals = normals, gloss = gloss)
    }
    var phase by remember(bitmap, columns, rows) { mutableFloatStateOf(0f) }
    val displayRate = (androidx.compose.ui.platform.LocalView.current.display?.refreshRate ?: 60f)
        .coerceIn(30f, 120f)
    LaunchedEffect(bitmap, columns, rows, displayRate) {
        var lastUpdateNanos = 0L
        var previousFrameNanos = 0L
        var slowFrames = 0
        var stableFrames = 0
        val targetFrameNanos = (1_000_000_000f / displayRate).toLong()
        val normalInterval = if (columns <= 24) maxOf(targetFrameNanos, 33_000_000L)
            else targetFrameNanos
        var adaptiveInterval = normalInterval
        while (true) {
            withFrameNanos { frameTime ->
                if (previousFrameNanos != 0L) {
                    val frameCost = frameTime - previousFrameNanos
                    if (frameCost > targetFrameNanos * 1.45f) {
                        slowFrames++
                        stableFrames = 0
                    } else if (frameCost < targetFrameNanos * 1.18f) {
                        stableFrames++
                        slowFrames = (slowFrames - 1).coerceAtLeast(0)
                    }
                    if (slowFrames >= 4) {
                        adaptiveInterval = maxOf(normalInterval, 33_000_000L)
                        slowFrames = 0
                    }
                    if (stableFrames >= 90) {
                        adaptiveInterval = normalInterval
                        stableFrames = 0
                    }
                }
                previousFrameNanos = frameTime
                if (lastUpdateNanos == 0L || frameTime - lastUpdateNanos >= adaptiveInterval) {
                    phase = (frameTime / 1_000_000_000f % 7f) / 7f
                    lastUpdateNanos = frameTime
                }
            }
        }
    }
    ComposeCanvas(
        modifier
    ) {
        val cellWidth = size.width / columns
        val cellHeight = size.height / rows
        // Światło kierunkowe porusza się przeciwnie do pochylenia urządzenia.
        val lightX = (0.42f - roll / 52f + kotlin.math.sin(phase * 6.28318f) * 0.12f)
            .coerceIn(-0.8f, 0.8f)
        val lightY = (0.62f + pitch / 52f).coerceIn(-0.8f, 0.8f)
        val lightZ = 0.82f
        val lightLength = kotlin.math.sqrt(lightX * lightX + lightY * lightY + lightZ * lightZ)
        val lx = lightX / lightLength
        val ly = lightY / lightLength
        val lz = lightZ / lightLength
        val vx = roll / 24f * 0.65f
        val vy = -pitch / 24f * 0.65f
        val viewLength = kotlin.math.sqrt(vx * vx + vy * vy + 1f)
        val hx = lx + vx / viewLength
        val hy = ly + vy / viewLength
        val hz = lz + 1f / viewLength
        val halfLength = kotlin.math.sqrt(hx * hx + hy * hy + hz * hz)
        val shininess = when (profile) { "matte" -> 8.0; "glossy", "holographic" -> 48.0; else -> 24.0 }
        for (y in 0 until rows) {
            for (x in 0 until columns) {
                val sample = y * columns + x
                val index = sample * 2
                val nx = opticalMaps.normals[index]
                val ny = opticalMaps.normals[index + 1]
                val nz = 1f
                val normalLength = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz)
                val diffuse = ((nx * lx + ny * ly + nz * lz) / normalLength).coerceAtLeast(0f)
                // Składowa zwierciadlana podbija krawędzie reliefu jak na lakierowanej powierzchni.
                val normalHalf = ((nx * hx + ny * hy + nz * hz) / (normalLength * halfLength)).coerceIn(0f, 1f)
                val specular = if (diffuse > 0f) normalHalf.toDouble().pow(shininess).toFloat() * opticalMaps.gloss[sample] else 0f
                // Fresnel: odbicie rośnie przy obserwacji powierzchni pod małym kątem.
                val viewDot = ((nx * vx + ny * vy + nz) / (normalLength * viewLength)).coerceIn(0f, 1f)
                val fresnel = (1f - viewDot).coerceIn(0f, 1f).toDouble().pow(5.0).toFloat()
                val diffractionPhase = (nx * 2.4f + ny * 1.7f + phase * 6.28318f + x * 0.11f + y * 0.07f)
                val interference = (0.5f + 0.5f * kotlin.math.sin(diffractionPhase * 3.2f)).coerceIn(0f, 1f)
                val profileGain = when (profile) {
                    "matte" -> 0.45f
                    "glossy" -> 1.30f
                    "holographic" -> 1.55f
                    else -> 1f
                }
                val alpha = ((diffuse * 0.025f + specular * 0.22f + fresnel * 0.17f) * profileGain * opticalMaps.gloss[sample])
                    .coerceIn(0f, 0.28f)
                if (alpha > 0.008f) {
                    val spectral = if (profile == "holographic") {
                        when ((x + y + (interference * 4f).toInt()) % 4) {
                            0 -> Color(0xFF8DE8FF)
                            1 -> Color(0xFFD7B8FF)
                            2 -> Color(0xFFFFD7A8)
                            else -> Color(0xFFB8FFD9)
                        }
                    } else Color(0xFFDAF4FF)
                    drawRect(
                        color = spectral.copy(alpha = (alpha * (0.72f + interference * 0.28f)).coerceIn(0f, 0.30f)),
                        topLeft = androidx.compose.ui.geometry.Offset(x * cellWidth, y * cellHeight),
                        size = androidx.compose.ui.geometry.Size(cellWidth + 0.7f, cellHeight + 0.7f)
                    )
                }
            }
        }
        if (raylight) {
        // Promień światła (raylight): szeroki pas i wąska, intensywniejsza krawędź.
        val rayPosition = (phase * 1.55f - 0.25f) * size.width + roll * size.width * 0.004f
        val rayStart = androidx.compose.ui.geometry.Offset(rayPosition, -size.height * 0.12f)
        val rayEnd = androidx.compose.ui.geometry.Offset(rayPosition + size.width * 0.52f, size.height * 1.08f)
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFF8BDFFF).copy(alpha = 0.025f),
                    Color.White.copy(alpha = 0.105f),
                    Color(0xFFB6E8FF).copy(alpha = 0.045f),
                    Color.Transparent
                ),
                start = rayStart,
                end = rayEnd
            )
        )
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.18f), Color.Transparent),
                start = androidx.compose.ui.geometry.Offset(rayPosition + size.width * 0.22f, 0f),
                end = androidx.compose.ui.geometry.Offset(rayPosition + size.width * 0.29f, size.height)
            )
        )
        }
    }
}

@androidx.annotation.RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun CredentialGpuOpticalLayer(
    bitmap: android.graphics.Bitmap,
    shader: android.graphics.RuntimeShader,
    strength: Float,
    pitch: Float,
    roll: Float,
    profile: String,
    bitDepth: Int,
    columns: Int,
    raylight: Boolean,
    modifier: Modifier
) {
    val bitmapShader = remember(bitmap) {
        android.graphics.BitmapShader(
            bitmap,
            android.graphics.Shader.TileMode.CLAMP,
            android.graphics.Shader.TileMode.CLAMP
        )
    }
    val paint = remember(shader) {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.shader = shader }
    }
    var phase by remember(shader) { mutableFloatStateOf(0f) }
    val displayRate = (androidx.compose.ui.platform.LocalView.current.display?.refreshRate ?: 60f)
        .coerceIn(30f, 120f)
    LaunchedEffect(shader, columns, displayRate) {
        var lastUpdate = 0L
        var previousFrame = 0L
        var slowFrames = 0
        var stableFrames = 0
        val targetFrameNanos = (1_000_000_000f / displayRate).toLong()
        val normalInterval = if (columns <= 24) maxOf(targetFrameNanos, 33_000_000L)
            else targetFrameNanos
        var adaptiveInterval = normalInterval
        while (true) {
            withFrameNanos { frame ->
                if (previousFrame != 0L) {
                    val frameCost = frame - previousFrame
                    if (frameCost > targetFrameNanos * 1.45f) {
                        slowFrames++
                        stableFrames = 0
                    } else if (frameCost < targetFrameNanos * 1.18f) {
                        stableFrames++
                        slowFrames = (slowFrames - 1).coerceAtLeast(0)
                    }
                    // Po kilku przeciążonych klatkach zmniejszamy częstotliwość zmian shadera.
                    if (slowFrames >= 4) {
                        adaptiveInterval = maxOf(normalInterval, 33_000_000L)
                        slowFrames = 0
                    }
                    // Powrót do pełnej płynności następuje dopiero po dłuższym stabilnym okresie.
                    if (stableFrames >= 90) {
                        adaptiveInterval = normalInterval
                        stableFrames = 0
                    }
                }
                previousFrame = frame
                if (lastUpdate == 0L || frame - lastUpdate >= adaptiveInterval) {
                    phase = (frame / 1_000_000_000f % 7f) / 7f
                    lastUpdate = frame
                }
            }
        }
    }
    ComposeCanvas(
        modifier
    ) {
        val width = size.width.coerceAtLeast(1f)
        val height = size.height.coerceAtLeast(1f)
        val matrix = android.graphics.Matrix().apply {
            setScale(bitmap.width / width, bitmap.height / height)
        }
        bitmapShader.setLocalMatrix(matrix)
        shader.setInputShader("source", bitmapShader)
        shader.setFloatUniform("resolution", width, height)
        shader.setFloatUniform("mapStep", width / bitmap.width.coerceAtLeast(1), height / bitmap.height.coerceAtLeast(1))
        val lightX = (0.42f - roll / 52f + kotlin.math.sin(phase * 6.28318f) * 0.12f).coerceIn(-0.8f, 0.8f)
        val lightY = (0.62f + pitch / 52f).coerceIn(-0.8f, 0.8f)
        shader.setFloatUniform("lightDir", lightX, lightY)
        shader.setFloatUniform("tilt", pitch / 24f, roll / 24f)
        shader.setFloatUniform("time", phase)
        shader.setFloatUniform("strength", strength.coerceIn(0f, 2.5f))
    shader.setFloatUniform("bitDepth", bitDepth.toFloat().coerceIn(4f, 8f))
        shader.setFloatUniform("profile", when (profile) {
            "matte" -> 0f
            "glossy" -> 2f
            "holographic" -> 3f
            else -> 1f
        })
        drawContext.canvas.nativeCanvas.drawRect(0f, 0f, width, height, paint)
        if (raylight) {
            val rayPosition = (phase * 1.55f - 0.25f) * width + roll * width * 0.004f
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.09f), Color.Transparent),
                    start = androidx.compose.ui.geometry.Offset(rayPosition, 0f),
                    end = androidx.compose.ui.geometry.Offset(rayPosition + width * 0.42f, height)
                )
            )
        }
    }
}

@Composable
private fun CredentialSpecularLayer(
    pitch: Float,
    roll: Float,
    modifier: Modifier = Modifier
) {
    var sweep by remember { mutableFloatStateOf(0f) }
    val displayRate = (androidx.compose.ui.platform.LocalView.current.display?.refreshRate ?: 60f)
        .coerceIn(30f, 120f)
    LaunchedEffect(displayRate) {
        var lastUpdateNanos = 0L
        var previousFrameNanos = 0L
        var slowFrames = 0
        var stableFrames = 0
        val targetFrameNanos = (1_000_000_000f / displayRate).toLong()
        val normalInterval = maxOf(targetFrameNanos, 16_000_000L)
        var adaptiveInterval = normalInterval
        while (true) {
            withFrameNanos { frameTime ->
                if (previousFrameNanos != 0L) {
                    val frameCost = frameTime - previousFrameNanos
                    if (frameCost > targetFrameNanos * 1.45f) {
                        slowFrames++
                        stableFrames = 0
                    } else if (frameCost < targetFrameNanos * 1.18f) {
                        stableFrames++
                        slowFrames = (slowFrames - 1).coerceAtLeast(0)
                    }
                    if (slowFrames >= 4) {
                        adaptiveInterval = maxOf(normalInterval, 33_000_000L)
                        slowFrames = 0
                    }
                    if (stableFrames >= 90) {
                        adaptiveInterval = normalInterval
                        stableFrames = 0
                    }
                }
                previousFrameNanos = frameTime
                if (lastUpdateNanos == 0L || frameTime - lastUpdateNanos >= adaptiveInterval) {
                    sweep = ((frameTime / 1_000_000_000f) % 6f) / 6f
                    lastUpdateNanos = frameTime
                }
            }
        }
    }
    ComposeCanvas(
        modifier.graphicsLayer {
            // Refleks zachowuje się jak osobna, lekko wypukła tafla nad dokumentem.
            translationX = roll * 0.22f * density
            translationY = -pitch * 0.18f * density
            rotationZ = roll * 0.018f
        }
    ) {
        val diagonal = size.width * 0.72f
        val travel = (sweep * 1.8f - 0.4f) * size.width + roll * size.width * 0.006f
        val top = -size.height * 0.25f + pitch * size.height * 0.002f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.015f),
                    Color(0xFFB8E8FF).copy(alpha = 0.105f),
                    Color.White.copy(alpha = 0.035f),
                    Color.Transparent
                ),
                start = androidx.compose.ui.geometry.Offset(travel, top),
                end = androidx.compose.ui.geometry.Offset(travel + diagonal, size.height * 1.2f)
            )
        )
        // Wąski refleks o innym kącie tworzy wrażenie załamania światła.
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFBCEBFF).copy(alpha = 0.055f),
                    Color.White.copy(alpha = 0.11f),
                    Color.Transparent
                ),
                start = androidx.compose.ui.geometry.Offset(travel + diagonal * 0.42f, 0f),
                end = androidx.compose.ui.geometry.Offset(travel + diagonal * 0.58f, size.height)
            )
        )
    }
}

@Composable
private fun CredentialCastShadowLayer(
    pitch: Float,
    roll: Float,
    depth: Float,
    centerX: Float,
    centerY: Float,
    widthFraction: Float,
    heightFraction: Float
) {
    ComposeCanvas(
        Modifier.fillMaxSize().graphicsLayer {
            // Cień ma własną płaszczyznę: jego przesunięcie jest większe
            // niż przesunięcie powierzchni, która go rzuca.
            translationX = roll * depth * 0.30f * density
            translationY = -pitch * depth * 0.26f * density
        }
    ) {
        val tiltX = roll / 24f
        val tiltY = pitch / 24f
        val shadowWidth = size.width * widthFraction
        val shadowHeight = size.height * heightFraction
        val castX = size.width * (0.018f + tiltX * 0.018f) * depth
        val castY = size.height * (0.022f + tiltY * 0.020f) * depth
        val center = androidx.compose.ui.geometry.Offset(
            size.width * centerX + castX,
            size.height * centerY + castY
        )
        val blurRadius = maxOf(shadowWidth, shadowHeight) * 0.72f
        // Szeroki, miękki półcień oraz węższy cień kontaktowy dają wrażenie
        // uniesienia warstwy nad podłożem bez twardych, sztucznych krawędzi.
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.19f * depth),
                    Color.Black.copy(alpha = 0.075f * depth),
                    Color.Transparent
                ),
                center = center,
                radius = blurRadius
            ),
            topLeft = androidx.compose.ui.geometry.Offset(
                center.x - shadowWidth * 0.58f,
                center.y - shadowHeight * 0.48f
            ),
            size = androidx.compose.ui.geometry.Size(shadowWidth * 1.16f, shadowHeight * 0.96f)
        )
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.12f * depth),
                    Color.Transparent
                ),
                center = androidx.compose.ui.geometry.Offset(center.x, center.y + shadowHeight * 0.08f),
                radius = blurRadius * 0.42f
            ),
            topLeft = androidx.compose.ui.geometry.Offset(
                center.x - shadowWidth * 0.46f,
                center.y - shadowHeight * 0.34f
            ),
            size = androidx.compose.ui.geometry.Size(shadowWidth * 0.92f, shadowHeight * 0.68f)
        )
    }
}

@Composable
private fun AnimatedHologram(assetId: String, modifier: Modifier = Modifier, play: Boolean, imageFilter: String = "none") {
    val context = LocalContext.current
    val movie = remember(context, assetId) {
        runCatching {
            val bytes = DocumentBrandStore.fileBytes(context, assetId) ?: return@runCatching null
            Movie.decodeStream(java.io.ByteArrayInputStream(bytes))
        }.getOrNull()
    }
    if (movie == null) return
    var frameNanos by remember(movie) { mutableLongStateOf(0L) }
    LaunchedEffect(movie, play) {
        frameNanos = 0L
        if (play) while (true) withFrameNanos { frameNanos = it }
    }
    ComposeCanvas(modifier) {
        val duration = movie.duration().coerceAtLeast(1)
        movie.setTime(if (play) ((frameNanos / 1_000_000L) % duration).toInt() else 0)
        val sourceWidth = movie.width().coerceAtLeast(1).toFloat()
        val sourceHeight = movie.height().coerceAtLeast(1).toFloat()
        val scale = minOf(size.width / sourceWidth, size.height / sourceHeight)
        val left = (size.width - sourceWidth * scale) / 2f
        val top = (size.height - sourceHeight * scale) / 2f
        val canvas = drawContext.canvas.nativeCanvas
        val saveCount = canvas.save()
        canvas.translate(left, top)
        canvas.scale(scale, scale)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val matrix = when (imageFilter) {
            "grayscale" -> android.graphics.ColorMatrix().apply { setSaturation(0f) }
            "sepia" -> android.graphics.ColorMatrix(floatArrayOf(
                0.393f, 0.769f, 0.189f, 0f, 0f,
                0.349f, 0.686f, 0.168f, 0f, 0f,
                0.272f, 0.534f, 0.131f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            ))
            else -> null
        }
        if (matrix != null) paint.colorFilter = android.graphics.ColorMatrixColorFilter(matrix)
        movie.draw(canvas, 0f, 0f, paint)
        canvas.restoreToCount(saveCount)
    }
}

internal fun formatIsoDateInput(input: String): String {
    // Keep special values such as "bezterminowo" intact; format numeric date entry only.
    if (input.any { !it.isDigit() && it !in setOf('-', '/', '.') && !it.isWhitespace() }) return input
    val digits = input.filter(Char::isDigit).take(8)
    return buildString {
        append(digits.take(4))
        if (digits.length >= 4) append('-')
        if (digits.length > 4) append(digits.drop(4).take(2))
        if (digits.length >= 6) append('-')
        if (digits.length > 6) append(digits.drop(6))
    }
}

internal fun isIsoDateField(fieldKey: String, label: String, placeholder: String = ""): Boolean {
    val key = fieldKey.lowercase()
    val caption = label.trim().lowercase()
    val hint = placeholder.trim().lowercase()
    return hint.startsWith("yyyy-mm-dd") || hint.startsWith("dd-mm-rrrr") ||
        caption.contains("data ") || caption.startsWith("data") ||
        caption.startsWith("date ") || caption.contains(" date") || caption.endsWith("date") ||
        key.contains("date") || key.contains("birth") || key.contains("expiry") ||
        key.contains("validto") || key.contains("validuntil") ||
        key.contains("issuedate") || key.contains("startdate") || key.contains("enddate")
}

internal fun isoDateInputPlaceholder(placeholder: String): String =
    if (placeholder.contains("bezterminowo", ignoreCase = true)) "RRRR-MM-DD / bezterminowo"
    else "RRRR-MM-DD"

@Composable
internal fun DocumentFieldEditor(
    documentKey: String,
    fieldKey: String,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    settingsState: androidx.compose.runtime.MutableState<LegitimacyPreviewSettings>,
    placeholder: String = "Wpisz dane",
    minLines: Int = 1,
    maxLines: Int = 1
) {
    val settings = settingsState.value
    val selectedSide = credentialFieldSide(
        fieldKey, settings.visibleFieldsConfigured, settings.visibleFields, settings.fieldSides
    )
    val context = LocalContext.current

    fun updateSide(target: String) {
        val current = settingsState.value
        val updated = current.copy(
            fieldSides = current.fieldSides + (fieldKey to target),
            visibleFields = if (target == CREDENTIAL_FIELD_HIDDEN)
                current.visibleFields - fieldKey else current.visibleFields + fieldKey,
            visibleFieldsConfigured = true
        )
        LegitimacyPreviewSettingsStore.save(context, documentKey, updated)
        settingsState.value = updated
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = { updated ->
                onValueChange(if (isIsoDateField(fieldKey, label, placeholder)) formatIsoDateInput(updated) else updated)
            },
            label = { Text(label) },
            placeholder = { Text(if (isIsoDateField(fieldKey, label, placeholder)) isoDateInputPlaceholder(placeholder) else placeholder) },
            modifier = Modifier.weight(1f),
            minLines = minLines,
            maxLines = maxLines
        )
        DocumentFieldSideSelector(selectedSide, ::updateSide)
    }
}

/** Compact selector keeps the field editable even on narrow screens. */
@Composable
internal fun DocumentFieldSideSelector(selectedSide: String, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val choices = listOf(
        CREDENTIAL_FIELD_HIDDEN to "Brak",
        CREDENTIAL_FIELD_FRONT to "Awers",
        CREDENTIAL_FIELD_BACK to "Rewers"
    )
    Box {
        OutlinedButton(onClick = { expanded = true }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
            Text(choices.firstOrNull { it.first == selectedSide }?.second ?: "Awers",
                style = MaterialTheme.typography.labelMedium)
            Text(" ⌄", style = MaterialTheme.typography.labelMedium)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            choices.forEach { (target, caption) ->
                DropdownMenuItem(text = { Text(caption) }, onClick = {
                    expanded = false
                    onChange(target)
                })
            }
        }
    }
}

@Composable
internal fun CredentialCardSides(
    documentKey: String,
    title: String,
    subtitle: String,
    holderName: String,
    fields: List<Triple<String, String, String>>,
    settings: LegitimacyPreviewSettings,
    photo: Bitmap? = null,
    fallbackBackgroundRes: Int = R.drawable.tlo_legitymacji_szare,
    assetRevision: Int = 0,
    validity: Boolean? = null
) {
    val presentationMode = loadDefaultDocumentPresentationMode(LocalContext.current)
    if (presentationMode != DocumentPresentationMode.LEGITIMACY) {
        when (presentationMode) {
            DocumentPresentationMode.CERTIFICATE -> DocumentCertificatePreview(
                documentKey, title, subtitle, holderName, fields, validity
            )
            DocumentPresentationMode.CSV -> DocumentCsvPreview(title, fields)
            DocumentPresentationMode.LEGITIMACY -> Unit
        }
        return
    }
    val (frontFields, reverseFields) = splitCredentialFieldsForSides(
        fields, settings.orientation, settings.visibleFieldsConfigured,
        settings.visibleFields, settings.fieldSides
    )
    if (!settings.showCard) {
        Text("Podgląd legitymacji jest wyłączony.", color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall)
        return
    }
    UnifiedCredentialCard(
        documentKey = documentKey,
        title = title,
        subtitle = subtitle,
        holderName = holderName,
        fields = frontFields,
        settings = settings,
        photo = photo,
        fallbackBackgroundRes = fallbackBackgroundRes,
        assetRevision = assetRevision,
        validity = validity
    )
    if (settings.showReverse && reverseFields.isNotEmpty()) {
        UnifiedCredentialCard(
            documentKey = "${documentKey}_reverse",
            title = "${title} — REWERS",
            subtitle = "Dalsze dane dokumentu",
            holderName = holderName,
            fields = reverseFields,
            settings = settings.copy(showPhoto = false, showFlag = false, showCrest = false,
                showLogo = false, showHologram = false),
            fallbackBackgroundRes = fallbackBackgroundRes,
            assetRevision = assetRevision,
            validity = validity
        )
    }
}

@Composable
internal fun CredentialTemplatePreview(
    documentKey: String,
    settings: LegitimacyPreviewSettings,
    assetRevision: Int = 0,
    values: Map<String, String>? = null
) {
    val title = if (documentKey == GLOBAL_LEGITIMACY_APPEARANCE_KEY) "Wspólny wygląd legitymacji"
        else documentBrandTargets.firstOrNull { it.first == documentKey }?.second ?: "Dokument"
    val allOptions = credentialFieldOptions(documentKey)
    val activeLoyaltyCount = if (documentKey == "loyalty_cards") {
        val storedCount = values?.get("loyaltyCardCount")?.toIntOrNull()
        storedCount?.coerceIn(1, 25) ?: (1..25).lastOrNull { number ->
            listOf("Store", "Program", "Number", "LocalId", "Barcode", "Qr", "Status")
                .any { suffix -> values?.get("loyalty$number$suffix").orEmpty().isNotBlank() }
        } ?: 1
    } else 25
    val options = if (documentKey == "loyalty_cards") allOptions.filter { (key, _) ->
        val cardNumber = Regex("^loyalty(\\d+)(Store|Program|Number|LocalId|Barcode|Qr|Status)$")
            .matchEntire(key)?.groupValues?.getOrNull(1)?.toIntOrNull()
        cardNumber == null || cardNumber <= activeLoyaltyCount
    } else allOptions
    val selectedCardFields = options.map { (key, label) ->
        Triple(key, label, values?.get(key).orEmpty().ifBlank { "—" })
    }
    val (frontFields, reverseFields) = splitCredentialFieldsForSides(
        selectedCardFields, settings.orientation, settings.visibleFieldsConfigured, settings.visibleFields, settings.fieldSides
    )
    val loyaltyHolder = if (documentKey == "loyalty_cards") {
        values?.get("loyalty1Store").orEmpty().ifBlank { values?.get("loyalty1Program").orEmpty() }
    } else ""
    val holderName = loyaltyHolder.ifBlank {
        values?.get("studentNames").orEmpty().ifBlank {
            values?.get("passportHolderNames").orEmpty().ifBlank {
                values?.get("disabilityPersonName").orEmpty().ifBlank {
                    listOf(values?.get("firstNames").orEmpty(), values?.get("lastName").orEmpty())
                        .filter { it.isNotBlank() }.joinToString(" ").ifBlank { "IMIĘ I NAZWISKO" }
                }
            }
        }
    }
    val photo = remember(values?.get("photo")) {
        runCatching {
            val encoded = values?.get("photo").orEmpty()
            if (encoded.isBlank()) null else {
                val bytes = android.util.Base64.decode(encoded, android.util.Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }.getOrNull()
    }
    if (settings.showCard) {
        UnifiedCredentialCard(
            documentKey = documentKey,
            title = title,
            subtitle = "",
            holderName = holderName,
            fields = frontFields,
            settings = settings,
            photo = photo,
            assetRevision = assetRevision,
            validity = values?.let { credentialValidityForDocument(documentKey, it) }
        )
        if (settings.showReverse && reverseFields.isNotEmpty()) {
            UnifiedCredentialCard(
                documentKey = "${documentKey}_reverse",
                title = "${title} — REWERS",
                subtitle = "Dalsze dane dokumentu",
                holderName = holderName,
                fields = reverseFields,
                settings = settings.copy(showPhoto = false, showFlag = false, showCrest = false, showLogo = false, showHologram = false),
                assetRevision = assetRevision,
                validity = values?.let { credentialValidityForDocument(documentKey, it) }
            )
        }
    } else {
        Text("Podgląd legitymacji jest wyłączony.", color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
internal fun LegitimacyReverseSide(title: String, issuer: String, number: String, validity: String, orientation: String = "PIONOWA") {
    val payload = remember(title, issuer, number, validity) {
        "OWD|${title.take(80)}|${number.take(48)}|${validity.take(32)}"
    }
    val qrBitmap = remember(payload) {
        runCatching {
            val hints = mapOf<EncodeHintType, Any>(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 1
            )
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 240, 240, hints)
            Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888).also { bitmap ->
                for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
                    bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                }
            }
        }.getOrNull()
    }
    Card(
        modifier = Modifier.fillMaxWidth().aspectRatio(if (orientation == "POZIOMA") 1.586f else 0.70f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("REWERS", fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
            Text(title, fontWeight = FontWeight.SemiBold)
            HorizontalDivider()
            Text("Wystawca: ${issuer.ifBlank { "Nie wskazano" }}")
            Text("Numer dokumentu: ${number.ifBlank { "—" }}")
            Text("Termin ważności: ${validity.ifBlank { "Nie określono" }}")
            Spacer(Modifier.weight(1f))
            if (qrBitmap != null) {
                Image(qrBitmap.asImageBitmap(), contentDescription = "Kod QR rewersu",
                    modifier = Modifier.size(168.dp).align(Alignment.CenterHorizontally))
            }
        }
    }
}


@Composable
internal fun CredentialAppearanceDefaultsScreen(onBack: () -> Unit, embedded: Boolean = false) {
    val layout = if (embedded) Modifier.fillMaxWidth()
        else Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    Column(
        layout,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(if (embedded) "Zwiń ustawienia wyglądu" else "‹  Powrót do zakładki Więcej",
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable(onClick = onBack).padding(vertical = 6.dp))
        if (!embedded) Text("Wspólny wygląd legitymacji", style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold)
        Text("Wspólne ustawienia wyglądu dotyczą wszystkich legitymacji. Tutaj ustawiasz orientację, rozmieszczenie i kolejność warstw, widoczność, rozmiar, obrót, typografię oraz wspólne grafiki: godło, flagę, logo i tło. Każdy element można rozwinąć do edycji albo usunąć; nowe warstwy dodajesz przyciskiem Dodaj element graficzny.",
            style = MaterialTheme.typography.bodySmall)
        CollapsibleGraphicSettingsSection("Informacja o pochodzeniu podglądu") {
            Text("Podgląd lokalny — nie stanowi dokumentu urzędowego.", style = MaterialTheme.typography.bodySmall)
        }
        CredentialAppearancePreset(GLOBAL_LEGITIMACY_APPEARANCE_KEY, "Ustawienia wyglądu wszystkich legitymacji")
    }
}

@Composable
private fun CredentialAppearancePreset(documentKey: String, title: String) {
    val state = rememberLegitimacyPreviewSettings(documentKey)
    MoreTileSurface {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            LegitimacyPreviewSettingsPanel(
                documentKey = documentKey,
                settings = state.value,
                onChange = { state.value = it },
                assetSelectionOnly = documentKey != GLOBAL_LEGITIMACY_APPEARANCE_KEY
            )
        }
    }
}
