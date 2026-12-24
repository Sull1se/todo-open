package design0.platform

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.TextUnit

enum class D0TextRole { PageTitle, SectionTitle1, CardTitle, UiSubtitle, BodyReading, BodyUi, Label, Caption, TagSmall, Meta, Code }

private data class StyleSpec(val family: List<String>, val size: TextUnit, val height: TextUnit,
    val weight: FontWeight, val spacing: TextUnit)

@Composable
fun D0Tokens.textStyle(role: D0TextRole, dynamicTitle: Boolean = false): TextStyle {
    val spec = when (role) {
        D0TextRole.PageTitle -> StyleSpec(typePageTitleFamily, typePageTitleSizeMobile, typePageTitleLineHeightSp, typePageTitleWeight, typePageTitleLetterSpacing)
        D0TextRole.SectionTitle1 -> StyleSpec(typeSectionTitle1Family, typeSectionTitle1SizeMobile, typeSectionTitle1LineHeightSp, typeSectionTitle1Weight, typeSectionTitle1LetterSpacing)
        D0TextRole.CardTitle -> StyleSpec(typeCardTitleFamily, typeCardTitleSizeMobile, typeCardTitleLineHeightSp, typeCardTitleWeight, typeCardTitleLetterSpacing)
        D0TextRole.UiSubtitle -> StyleSpec(typeUiSubtitleFamily, typeUiSubtitleSizeMobile, typeUiSubtitleLineHeightSp, typeUiSubtitleWeight, typeUiSubtitleLetterSpacing)
        D0TextRole.BodyReading -> StyleSpec(typeBodyReadingFamily, typeBodyReadingSizeMobile, typeBodyReadingLineHeightSp, typeBodyReadingWeight, typeBodyReadingLetterSpacing)
        D0TextRole.BodyUi -> StyleSpec(typeBodyUiFamily, typeBodyUiSizeMobile, typeBodyUiLineHeightSp, typeBodyUiWeight, typeBodyUiLetterSpacing)
        D0TextRole.Label -> StyleSpec(typeLabelFamily, typeLabelSizeMobile, typeLabelLineHeightSp, typeLabelWeight, typeLabelLetterSpacing)
        D0TextRole.Caption -> StyleSpec(typeCaptionFamily, typeCaptionSizeMobile, typeCaptionLineHeightSp, typeCaptionWeight, typeCaptionLetterSpacing)
        D0TextRole.TagSmall -> StyleSpec(typeTagSmallFamily, typeTagSmallSize, typeTagSmallLineHeightSp, typeTagSmallWeight, typeTagSmallLetterSpacing)
        D0TextRole.Meta -> StyleSpec(typeMetaFamily, typeMetaSize, typeMetaLineHeightSp, typeMetaWeight, typeMetaLetterSpacing)
        D0TextRole.Code -> StyleSpec(typeCodeFamily, typeCodeSizeMobile, typeCodeLineHeightSp, typeCodeWeight, typeCodeLetterSpacing)
    }
    val family = when (spec.family.first()) {
        "monospace" -> FontFamily.Monospace
        "serif" -> if (dynamicTitle && script == D0Script.Cjk) FontFamily.SansSerif else FontFamily.Serif
        else -> FontFamily.SansSerif
    }
    return TextStyle(fontFamily = family, fontWeight = spec.weight, fontSize = spec.size,
        lineHeight = spec.height, letterSpacing = spec.spacing,
        fontFeatureSettings = if (role == D0TextRole.Code) "liga off, calt off" else null)
}

@Composable
fun D0Tokens.materialTypography(): Typography {
    val pageTitle = textStyle(D0TextRole.PageTitle, dynamicTitle = true)
    val sectionTitle1 = textStyle(D0TextRole.SectionTitle1, dynamicTitle = true)
    val cardTitle = textStyle(D0TextRole.CardTitle, dynamicTitle = true)
    val uiSubtitle = textStyle(D0TextRole.UiSubtitle, dynamicTitle = true)
    val bodyReading = textStyle(D0TextRole.BodyReading, dynamicTitle = true)
    val bodyUi = textStyle(D0TextRole.BodyUi, dynamicTitle = true)
    val label = textStyle(D0TextRole.Label, dynamicTitle = true)
    val caption = textStyle(D0TextRole.Caption, dynamicTitle = true)
    val tagSmall = textStyle(D0TextRole.TagSmall, dynamicTitle = true)
    val meta = textStyle(D0TextRole.Meta, dynamicTitle = true)
    return Typography(
        displayLarge = pageTitle, displayLargeEmphasized = pageTitle,
        displayMedium = pageTitle, displayMediumEmphasized = pageTitle,
        displaySmall = sectionTitle1, displaySmallEmphasized = sectionTitle1,
        headlineLarge = pageTitle, headlineLargeEmphasized = pageTitle,
        headlineMedium = sectionTitle1, headlineMediumEmphasized = sectionTitle1,
        headlineSmall = cardTitle, headlineSmallEmphasized = cardTitle,
        titleLarge = cardTitle, titleLargeEmphasized = cardTitle,
        titleMedium = uiSubtitle, titleMediumEmphasized = uiSubtitle,
        titleSmall = label, titleSmallEmphasized = label,
        bodyLarge = bodyReading, bodyLargeEmphasized = bodyReading,
        bodyMedium = bodyUi, bodyMediumEmphasized = bodyUi,
        bodySmall = caption, bodySmallEmphasized = caption,
        labelLarge = label, labelLargeEmphasized = label,
        labelMedium = tagSmall, labelMediumEmphasized = tagSmall,
        labelSmall = meta, labelSmallEmphasized = meta,
    )
}
