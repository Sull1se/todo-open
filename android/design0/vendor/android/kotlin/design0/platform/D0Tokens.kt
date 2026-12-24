package design0.platform

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

data class D0Shadow(val x: Dp, val y: Dp, val blur: Dp, val spread: Dp, val color: Color)

enum class D0Theme { Dark, Light, Oled }
object D0ThemeDark {
    val colorAccentLink = Color(0xFFE38F72)
    val colorAccentLinkHover = Color(0xFFEDA58C)
    val colorIconDanger = Color(0xFFE07468)
    val colorIconDisabled = Color(0xFFB0AEA5).copy(alpha = 0.38f)
    val colorIconInfo = Color(0xFF6A9BCC)
    val colorIconPrimary = Color(0xFFFAF9F5)
    val colorIconSecondary = Color(0xFFB0AEA5)
    val colorIconSuccess = Color(0xFF94AD78)
    val colorIconWarning = Color(0xFFD4A27F)
    val colorOverlayHover = Color(0xFFF0EEE6).copy(alpha = 0.08f)
    val colorOverlayPressed = Color(0xFFF0EEE6).copy(alpha = 0.14f)
    val colorOverlaySelected = Color(0xFFF0EEE6).copy(alpha = 0.12f)
    val colorOverlayStrokeFloat = Color(0xFFF0EEE6).copy(alpha = 0.12f)
    val colorOverlayStrokeStrong = Color(0xFFF0EEE6).copy(alpha = 0.24f)
    val colorOverlayStrokeWeak = Color(0xFFF0EEE6).copy(alpha = 0.14f)
    val colorScrim = Color(0xFF000000).copy(alpha = 0.55f)
    val colorShadow = Color(0xFF000000).copy(alpha = 0.4f)
    val colorStateHoverOnCanvas = Color(0xFF262524)
    val colorStateHoverOnDeepRecess = Color(0xFF21211F)
    val colorStateHoverOnFloat = Color(0xFF363634)
    val colorStateHoverOnRaised = Color(0xFF302F2D)
    val colorStateHoverOnRecess = Color(0xFF232321)
    val colorStatePressedOnCanvas = Color(0xFF333331)
    val colorStatePressedOnDeepRecess = Color(0xFF2F2E2C)
    val colorStatePressedOnFloat = Color(0xFF42423F)
    val colorStatePressedOnRaised = Color(0xFF3C3B39)
    val colorStatePressedOnRecess = Color(0xFF30302E)
    val colorStateSelectedAccentOnCanvas = Color(0xFF2C201B)
    val colorStateSelectedAccentOnRaised = Color(0xFF352924)
    val colorStateSelectedAccentOnRecess = Color(0xFF291D19)
    val colorStateSelectedOnCanvas = Color(0xFF2E2E2C)
    val colorStateSelectedOnDeepRecess = Color(0xFF2A2A28)
    val colorStateSelectedOnFloat = Color(0xFF3E3E3B)
    val colorStateSelectedOnRaised = Color(0xFF383735)
    val colorStateSelectedOnRecess = Color(0xFF2C2C2A)
    val colorStatusErrorBgOverlay = Color(0xFFE07468).copy(alpha = 0.1f)
    val colorStatusErrorBgOnCanvas = Color(0xFF281E1C)
    val colorStatusErrorBgOnDeepRecess = Color(0xFF241917)
    val colorStatusErrorBgOnFloat = Color(0xFF392E2B)
    val colorStatusErrorBgOnRaised = Color(0xFF322725)
    val colorStatusErrorBgOnRecess = Color(0xFF261B19)
    val colorStatusErrorIcon = Color(0xFFE07468)
    val colorStatusErrorText = Color(0xFFE9A49B)
    val colorStatusInfoBgOverlay = Color(0xFF6A9BCC).copy(alpha = 0.1f)
    val colorStatusInfoBgOnCanvas = Color(0xFF1D2226)
    val colorStatusInfoBgOnDeepRecess = Color(0xFF181D21)
    val colorStatusInfoBgOnFloat = Color(0xFF2D3235)
    val colorStatusInfoBgOnRaised = Color(0xFF272B2F)
    val colorStatusInfoBgOnRecess = Color(0xFF1A1F23)
    val colorStatusInfoIcon = Color(0xFF6A9BCC)
    val colorStatusInfoText = Color(0xFF9BBBDA)
    val colorStatusPendingBgOverlay = Color(0xFF9E97DD).copy(alpha = 0.1f)
    val colorStatusPendingBgOnCanvas = Color(0xFF222127)
    val colorStatusPendingBgOnDeepRecess = Color(0xFF1D1D23)
    val colorStatusPendingBgOnFloat = Color(0xFF323137)
    val colorStatusPendingBgOnRaised = Color(0xFF2C2A30)
    val colorStatusPendingBgOnRecess = Color(0xFF1F1E25)
    val colorStatusPendingIcon = Color(0xFF9E97DD)
    val colorStatusPendingText = Color(0xFFC2C0E3)
    val colorStatusSuccessBgOverlay = Color(0xFF94AD78).copy(alpha = 0.1f)
    val colorStatusSuccessBgOnCanvas = Color(0xFF21231D)
    val colorStatusSuccessBgOnDeepRecess = Color(0xFF1C1F19)
    val colorStatusSuccessBgOnFloat = Color(0xFF31342C)
    val colorStatusSuccessBgOnRaised = Color(0xFF2B2C26)
    val colorStatusSuccessBgOnRecess = Color(0xFF1E211A)
    val colorStatusSuccessIcon = Color(0xFF94AD78)
    val colorStatusSuccessText = Color(0xFFACBF96)
    val colorStatusWarningBgOverlay = Color(0xFFD4A27F).copy(alpha = 0.1f)
    val colorStatusWarningBgOnCanvas = Color(0xFF27221E)
    val colorStatusWarningBgOnDeepRecess = Color(0xFF231E19)
    val colorStatusWarningBgOnFloat = Color(0xFF37322D)
    val colorStatusWarningBgOnRaised = Color(0xFF312B27)
    val colorStatusWarningBgOnRecess = Color(0xFF25201B)
    val colorStatusWarningIcon = Color(0xFFD4A27F)
    val colorStatusWarningText = Color(0xFFDBB294)
    val colorStrokeControl = Color(0xFF91908A)
    val colorStrokeControlOnDeepRecess = Color(0xFF91908A)
    val colorStrokeFloatOnFloat = Color(0xFF3E3E3B)
    val colorStrokeStrongOnCanvas = Color(0xFF494846)
    val colorStrokeStrongOnDeepRecess = Color(0xFF454542)
    val colorStrokeStrongOnFloat = Color(0xFF565653)
    val colorStrokeStrongOnRaised = Color(0xFF51504D)
    val colorStrokeStrongOnRecess = Color(0xFF474643)
    val colorStrokeWeakOnCanvas = Color(0xFF333331)
    val colorStrokeWeakOnDeepRecess = Color(0xFF2F2E2C)
    val colorStrokeWeakOnFloat = Color(0xFF42423F)
    val colorStrokeWeakOnRaised = Color(0xFF3C3B39)
    val colorStrokeWeakOnRecess = Color(0xFF30302E)
    val colorSurfaceCanvas = Color(0xFF141413)
    val colorSurfaceDeepRecess = Color(0xFF0F0F0E)
    val colorSurfaceFloat = Color(0xFF262624)
    val colorSurfaceRaised = Color(0xFF1F1E1D)
    val colorSurfaceRecess = Color(0xFF111110)
    val colorTextBody = Color(0xFFF0EEE6)
    val colorTextSecondary = Color(0xFFB0AEA5)
    val colorTextStrong = Color(0xFFFAF9F5)
    val colorTextWeak = Color(0xFF9C9A92)
    val shadowHigh = D0Shadow(0.dp, 12.dp, 32.dp, 0.dp, Color(0xFF000000).copy(alpha = 0.4f))
    val shadowLow = D0Shadow(0.dp, 4.dp, 16.dp, 0.dp, Color(0xFF000000).copy(alpha = 0.4f))
    val shadowNone = D0Shadow(0.dp, 0.dp, 0.dp, 0.dp, Color(0xFF000000).copy(alpha = 0.4f))
}

object D0ThemeLight {
    val colorAccentLink = Color(0xFFA04A2C)
    val colorAccentLinkHover = Color(0xFF8A3F25)
    val colorIconDanger = Color(0xFFBF4D43)
    val colorIconDisabled = Color(0xFF5E5D59).copy(alpha = 0.38f)
    val colorIconInfo = Color(0xFF4A7AA8)
    val colorIconPrimary = Color(0xFF141413)
    val colorIconSecondary = Color(0xFF5E5D59)
    val colorIconSuccess = Color(0xFF4C6A37)
    val colorIconWarning = Color(0xFF8A6A1F)
    val colorOverlayHover = Color(0xFF141413).copy(alpha = 0.05f)
    val colorOverlayPressed = Color(0xFF141413).copy(alpha = 0.12f)
    val colorOverlaySelected = Color(0xFF141413).copy(alpha = 0.1f)
    val colorOverlayStrokeFloat = Color(0xFF000000).copy(alpha = 0.34f)
    val colorOverlayStrokeStrong = Color(0xFF141413).copy(alpha = 0.3f)
    val colorOverlayStrokeWeak = Color(0xFF141413).copy(alpha = 0.15f)
    val colorScrim = Color(0xFF000000).copy(alpha = 0.32f)
    val colorShadow = Color(0xFF141413).copy(alpha = 0.12f)
    val colorStateHoverOnCanvas = Color(0xFFEFEEEA)
    val colorStateHoverOnDeepRecess = Color(0xFFDDDCD2)
    val colorStateHoverOnFloat = Color(0xFFF3F3F3)
    val colorStateHoverOnRaised = Color(0xFFF3F3F3)
    val colorStateHoverOnRecess = Color(0xFFE5E3DB)
    val colorStatePressedOnCanvas = Color(0xFFDEDEDA)
    val colorStatePressedOnDeepRecess = Color(0xFFCFCDC4)
    val colorStatePressedOnFloat = Color(0xFFE3E3E3)
    val colorStatePressedOnRaised = Color(0xFFE3E3E3)
    val colorStatePressedOnRecess = Color(0xFFD6D4CD)
    val colorStateSelectedAccentOnCanvas = Color(0xFFF6E9E2)
    val colorStateSelectedAccentOnRaised = Color(0xFFFAEFEB)
    val colorStateSelectedAccentOnRecess = Color(0xFFEDE0D5)
    val colorStateSelectedOnCanvas = Color(0xFFE3E2DE)
    val colorStateSelectedOnDeepRecess = Color(0xFFD3D1C8)
    val colorStateSelectedOnFloat = Color(0xFFE8E8E7)
    val colorStateSelectedOnRaised = Color(0xFFE8E8E7)
    val colorStateSelectedOnRecess = Color(0xFFDAD8D1)
    val colorStatusErrorBgOverlay = Color(0xFFEBCECE)
    val colorStatusErrorBgOnCanvas = Color(0xFFEBCECE)
    val colorStatusErrorBgOnDeepRecess = Color(0xFFEBCECE)
    val colorStatusErrorBgOnFloat = Color(0xFFEBCECE)
    val colorStatusErrorBgOnRaised = Color(0xFFEBCECE)
    val colorStatusErrorBgOnRecess = Color(0xFFEBCECE)
    val colorStatusErrorIcon = Color(0xFFBF4D43)
    val colorStatusErrorText = Color(0xFF9A3A32)
    val colorStatusInfoBgOverlay = Color(0xFFE3EAEE)
    val colorStatusInfoBgOnCanvas = Color(0xFFE3EAEE)
    val colorStatusInfoBgOnDeepRecess = Color(0xFFE3EAEE)
    val colorStatusInfoBgOnFloat = Color(0xFFE3EAEE)
    val colorStatusInfoBgOnRaised = Color(0xFFE3EAEE)
    val colorStatusInfoBgOnRecess = Color(0xFFE3EAEE)
    val colorStatusInfoIcon = Color(0xFF4A7AA8)
    val colorStatusInfoText = Color(0xFF40668C)
    val colorStatusPendingBgOverlay = Color(0xFFE3E2F8)
    val colorStatusPendingBgOnCanvas = Color(0xFFE3E2F8)
    val colorStatusPendingBgOnDeepRecess = Color(0xFFE3E2F8)
    val colorStatusPendingBgOnFloat = Color(0xFFE3E2F8)
    val colorStatusPendingBgOnRaised = Color(0xFFE3E2F8)
    val colorStatusPendingBgOnRecess = Color(0xFFE3E2F8)
    val colorStatusPendingIcon = Color(0xFF6156A3)
    val colorStatusPendingText = Color(0xFF514886)
    val colorStatusSuccessBgOverlay = Color(0xFFBCD1CA)
    val colorStatusSuccessBgOnCanvas = Color(0xFFBCD1CA)
    val colorStatusSuccessBgOnDeepRecess = Color(0xFFBCD1CA)
    val colorStatusSuccessBgOnFloat = Color(0xFFBCD1CA)
    val colorStatusSuccessBgOnRaised = Color(0xFFBCD1CA)
    val colorStatusSuccessBgOnRecess = Color(0xFFBCD1CA)
    val colorStatusSuccessIcon = Color(0xFF4C6A37)
    val colorStatusSuccessText = Color(0xFF3D5A47)
    val colorStatusWarningBgOverlay = Color(0xFFEBDBBC)
    val colorStatusWarningBgOnCanvas = Color(0xFFEBDBBC)
    val colorStatusWarningBgOnDeepRecess = Color(0xFFEBDBBC)
    val colorStatusWarningBgOnFloat = Color(0xFFEBDBBC)
    val colorStatusWarningBgOnRaised = Color(0xFFEBDBBC)
    val colorStatusWarningBgOnRecess = Color(0xFFEBDBBC)
    val colorStatusWarningIcon = Color(0xFF8A6A1F)
    val colorStatusWarningText = Color(0xFF6F5519)
    val colorStrokeControl = Color(0xFF87867F)
    val colorStrokeControlOnDeepRecess = Color(0xFF73726C)
    val colorStrokeFloatOnFloat = Color(0xFFA8A8A8)
    val colorStrokeStrongOnCanvas = Color(0xFFB5B4B1)
    val colorStrokeStrongOnDeepRecess = Color(0xFFA8A7A0)
    val colorStrokeStrongOnFloat = Color(0xFFB9B9B8)
    val colorStrokeStrongOnRaised = Color(0xFFB9B9B8)
    val colorStrokeStrongOnRecess = Color(0xFFAEADA7)
    val colorStrokeWeakOnCanvas = Color(0xFFD8D7D3)
    val colorStrokeWeakOnDeepRecess = Color(0xFFC8C7BE)
    val colorStrokeWeakOnFloat = Color(0xFFDCDCDC)
    val colorStrokeWeakOnRaised = Color(0xFFDCDCDC)
    val colorStrokeWeakOnRecess = Color(0xFFCFCDC6)
    val colorSurfaceCanvas = Color(0xFFFAF9F5)
    val colorSurfaceDeepRecess = Color(0xFFE8E6DC)
    val colorSurfaceFloat = Color(0xFFFFFFFF)
    val colorSurfaceRaised = Color(0xFFFFFFFF)
    val colorSurfaceRecess = Color(0xFFF0EEE6)
    val colorTextBody = Color(0xFF3D3D3A)
    val colorTextSecondary = Color(0xFF5E5D59)
    val colorTextStrong = Color(0xFF141413)
    val colorTextWeak = Color(0xFF87867F)
    val shadowHigh = D0Shadow(0.dp, 12.dp, 32.dp, 0.dp, Color(0xFF141413).copy(alpha = 0.12f))
    val shadowLow = D0Shadow(0.dp, 4.dp, 16.dp, 0.dp, Color(0xFF141413).copy(alpha = 0.12f))
    val shadowNone = D0Shadow(0.dp, 0.dp, 0.dp, 0.dp, Color(0xFF141413).copy(alpha = 0.12f))
}

object D0ThemeOled {
    val colorAccentLink = Color(0xFFE38F72)
    val colorAccentLinkHover = Color(0xFFEDA58C)
    val colorIconDanger = Color(0xFFE07468)
    val colorIconDisabled = Color(0xFF9C9A92).copy(alpha = 0.38f)
    val colorIconInfo = Color(0xFF6A9BCC)
    val colorIconPrimary = Color(0xFFE8E6DC)
    val colorIconSecondary = Color(0xFF9C9A92)
    val colorIconSuccess = Color(0xFF94AD78)
    val colorIconWarning = Color(0xFFD4A27F)
    val colorOverlayHover = Color(0xFFF0EEE6).copy(alpha = 0.1f)
    val colorOverlayPressed = Color(0xFFF0EEE6).copy(alpha = 0.17f)
    val colorOverlaySelected = Color(0xFFF0EEE6).copy(alpha = 0.15f)
    val colorOverlayStrokeFloat = Color(0xFFFFFFFF).copy(alpha = 0.14f)
    val colorOverlayStrokeStrong = Color(0xFFF0EEE6).copy(alpha = 0.24f)
    val colorOverlayStrokeWeak = Color(0xFFF0EEE6).copy(alpha = 0.14f)
    val colorScrim = Color(0xFF000000).copy(alpha = 0.6f)
    val colorShadow = Color(0xFF000000).copy(alpha = 0f)
    val colorStateHoverOnCanvas = Color(0xFF181817)
    val colorStateHoverOnDeepRecess = Color(0xFF181817)
    val colorStateHoverOnFloat = Color(0xFF343331)
    val colorStateHoverOnRaised = Color(0xFF2A2A28)
    val colorStateHoverOnRecess = Color(0xFF181817)
    val colorStatePressedOnCanvas = Color(0xFF292827)
    val colorStatePressedOnDeepRecess = Color(0xFF292827)
    val colorStatePressedOnFloat = Color(0xFF43413F)
    val colorStatePressedOnRaised = Color(0xFF393937)
    val colorStatePressedOnRecess = Color(0xFF292827)
    val colorStateSelectedAccentOnCanvas = Color(0xFF1A0E0A)
    val colorStateSelectedAccentOnRaised = Color(0xFF2C201B)
    val colorStateSelectedAccentOnRecess = Color(0xFF1A0E0A)
    val colorStateSelectedOnCanvas = Color(0xFF242423)
    val colorStateSelectedOnDeepRecess = Color(0xFF242423)
    val colorStateSelectedOnFloat = Color(0xFF3E3D3B)
    val colorStateSelectedOnRaised = Color(0xFF353533)
    val colorStateSelectedOnRecess = Color(0xFF242423)
    val colorStatusErrorBgOverlay = Color(0xFFE07468).copy(alpha = 0.1f)
    val colorStatusErrorBgOnCanvas = Color(0xFF160C0A)
    val colorStatusErrorBgOnDeepRecess = Color(0xFF160C0A)
    val colorStatusErrorBgOnFloat = Color(0xFF322725)
    val colorStatusErrorBgOnRaised = Color(0xFF281E1C)
    val colorStatusErrorBgOnRecess = Color(0xFF160C0A)
    val colorStatusErrorIcon = Color(0xFFE07468)
    val colorStatusErrorText = Color(0xFFE9A49B)
    val colorStatusInfoBgOverlay = Color(0xFF6A9BCC).copy(alpha = 0.1f)
    val colorStatusInfoBgOnCanvas = Color(0xFF0B1014)
    val colorStatusInfoBgOnDeepRecess = Color(0xFF0B1014)
    val colorStatusInfoBgOnFloat = Color(0xFF272B2F)
    val colorStatusInfoBgOnRaised = Color(0xFF1D2226)
    val colorStatusInfoBgOnRecess = Color(0xFF0B1014)
    val colorStatusInfoIcon = Color(0xFF6A9BCC)
    val colorStatusInfoText = Color(0xFF9BBBDA)
    val colorStatusPendingBgOverlay = Color(0xFF9E97DD).copy(alpha = 0.1f)
    val colorStatusPendingBgOnCanvas = Color(0xFF100F16)
    val colorStatusPendingBgOnDeepRecess = Color(0xFF100F16)
    val colorStatusPendingBgOnFloat = Color(0xFF2C2A30)
    val colorStatusPendingBgOnRaised = Color(0xFF222127)
    val colorStatusPendingBgOnRecess = Color(0xFF100F16)
    val colorStatusPendingIcon = Color(0xFF9E97DD)
    val colorStatusPendingText = Color(0xFFC2C0E3)
    val colorStatusSuccessBgOverlay = Color(0xFF94AD78).copy(alpha = 0.1f)
    val colorStatusSuccessBgOnCanvas = Color(0xFF0F110C)
    val colorStatusSuccessBgOnDeepRecess = Color(0xFF0F110C)
    val colorStatusSuccessBgOnFloat = Color(0xFF2B2C26)
    val colorStatusSuccessBgOnRaised = Color(0xFF21231D)
    val colorStatusSuccessBgOnRecess = Color(0xFF0F110C)
    val colorStatusSuccessIcon = Color(0xFF94AD78)
    val colorStatusSuccessText = Color(0xFFACBF96)
    val colorStatusWarningBgOverlay = Color(0xFFD4A27F).copy(alpha = 0.1f)
    val colorStatusWarningBgOnCanvas = Color(0xFF15100D)
    val colorStatusWarningBgOnDeepRecess = Color(0xFF15100D)
    val colorStatusWarningBgOnFloat = Color(0xFF312B27)
    val colorStatusWarningBgOnRaised = Color(0xFF27221E)
    val colorStatusWarningBgOnRecess = Color(0xFF15100D)
    val colorStatusWarningIcon = Color(0xFFD4A27F)
    val colorStatusWarningText = Color(0xFFDBB294)
    val colorStrokeControl = Color(0xFF73726C)
    val colorStrokeControlOnDeepRecess = Color(0xFF73726C)
    val colorStrokeFloatOnFloat = Color(0xFF3E3E3D)
    val colorStrokeStrongOnCanvas = Color(0xFF3A3937)
    val colorStrokeStrongOnDeepRecess = Color(0xFF3A3937)
    val colorStrokeStrongOnFloat = Color(0xFF51504D)
    val colorStrokeStrongOnRaised = Color(0xFF494846)
    val colorStrokeStrongOnRecess = Color(0xFF3A3937)
    val colorStrokeWeakOnCanvas = Color(0xFF222120)
    val colorStrokeWeakOnDeepRecess = Color(0xFF222120)
    val colorStrokeWeakOnFloat = Color(0xFF3C3B39)
    val colorStrokeWeakOnRaised = Color(0xFF333331)
    val colorStrokeWeakOnRecess = Color(0xFF222120)
    val colorSurfaceCanvas = Color(0xFF000000)
    val colorSurfaceDeepRecess = Color(0xFF000000)
    val colorSurfaceFloat = Color(0xFF1F1E1D)
    val colorSurfaceRaised = Color(0xFF141413)
    val colorSurfaceRecess = Color(0xFF000000)
    val colorTextBody = Color(0xFFD1CFC5)
    val colorTextSecondary = Color(0xFF9C9A92)
    val colorTextStrong = Color(0xFFE8E6DC)
    val colorTextWeak = Color(0xFF87867F)
    val shadowHigh = D0Shadow(0.dp, 0.dp, 0.dp, 0.dp, Color(0xFF000000).copy(alpha = 0f))
    val shadowLow = D0Shadow(0.dp, 0.dp, 0.dp, 0.dp, Color(0xFF000000).copy(alpha = 0f))
    val shadowNone = D0Shadow(0.dp, 0.dp, 0.dp, 0.dp, Color(0xFF000000).copy(alpha = 0f))
}

enum class D0Script { Cjk, Latin }
object D0ScriptCjk {
    val fontFamilyBrand = listOf("serif")
    val fontFamilyEyebrow = listOf("sans-serif")
    val fontFamilyReading = listOf("sans-serif")
    val typeArticleSectionTitleFamily = listOf("serif")
    val typeBodyReadingFamily = listOf("sans-serif")
    val typeBodyReadingLineHeightSp = 29.sp
    val typeCardTitleFamily = listOf("serif")
    val typeDisplayLFamily = listOf("serif")
    val typeDisplayMFamily = listOf("serif")
    val typeEyebrowFamily = listOf("sans-serif")
    val typePageTitleFamily = listOf("serif")
    val typeSectionTitle1Family = listOf("serif")
    val typeSectionTitle2Family = listOf("serif")
}

object D0ScriptLatin {
    val fontFamilyBrand = listOf("serif")
    val fontFamilyEyebrow = listOf("monospace")
    val fontFamilyReading = listOf("serif")
    val typeArticleSectionTitleFamily = listOf("serif")
    val typeBodyReadingFamily = listOf("serif")
    val typeBodyReadingLineHeightSp = 27.sp
    val typeCardTitleFamily = listOf("serif")
    val typeDisplayLFamily = listOf("serif")
    val typeDisplayMFamily = listOf("serif")
    val typeEyebrowFamily = listOf("monospace")
    val typePageTitleFamily = listOf("serif")
    val typeSectionTitle1Family = listOf("serif")
    val typeSectionTitle2Family = listOf("serif")
}

enum class D0Density { Comfortable, Compact, Spacious }
object D0DensityComfortable {
    val iconGapText = 8.dp
    val sizeDensityControlMinHeight = 40.dp
    val sizeDensityRowMinHeight = 48.dp
    val spaceCardPadding = 24.dp
    val spaceGroup = 24.dp
    val spaceInline = 8.dp
    val spaceItem = 16.dp
    val spaceRelated = 8.dp
    val spaceSection = 64.dp
}

object D0DensityCompact {
    val iconGapText = 4.dp
    val sizeDensityControlMinHeight = 32.dp
    val sizeDensityRowMinHeight = 32.dp
    val spaceCardPadding = 16.dp
    val spaceGroup = 16.dp
    val spaceInline = 4.dp
    val spaceItem = 12.dp
    val spaceRelated = 4.dp
    val spaceSection = 48.dp
}

object D0DensitySpacious {
    val iconGapText = 8.dp
    val sizeDensityControlMinHeight = 48.dp
    val sizeDensityRowMinHeight = 56.dp
    val spaceCardPadding = 32.dp
    val spaceGroup = 32.dp
    val spaceInline = 8.dp
    val spaceItem = 16.dp
    val spaceRelated = 8.dp
    val spaceSection = 96.dp
}

enum class D0Window { Compact, Expanded, Large, Medium }
object D0WindowCompact {
    val spaceGridGap = 16.dp
    val spacePageGutter = 16.dp
}

object D0WindowExpanded {
    val spaceGridGap = 24.dp
    val spacePageGutter = 32.dp
}

object D0WindowLarge {
    val spaceGridGap = 24.dp
    val spacePageGutter = 48.dp
}

object D0WindowMedium {
    val spaceGridGap = 24.dp
    val spacePageGutter = 24.dp
}

enum class D0Input { Coarse, Fine }
enum class D0Motion { NoPreference, Reduce }
object D0MotionNoPreference {
    val iconVariantFadeDuration = 120
    val motionDistanceStandard = 8.dp
    val motionDistanceSubtle = 4.dp
    val motionDurationFast = 120
    val motionDurationFastExit = 90
    val motionDurationNormal = 220
    val motionDurationNormalExit = 165
    val motionDurationSlow = 360
    val motionDurationSlowExit = 270
    val motionLoopLoadingPeriod = 1800
    val motionScaleDialog = 0.98f
    val motionScalePopover = 0.97f
}

object D0MotionReduce {
    val iconVariantFadeDuration = 0
    val motionDistanceStandard = 0.dp
    val motionDistanceSubtle = 0.dp
    val motionDurationFast = 0
    val motionDurationFastExit = 0
    val motionDurationNormal = 0
    val motionDurationNormalExit = 0
    val motionDurationSlow = 0
    val motionDurationSlowExit = 0
    val motionLoopLoadingPeriod = 0
    val motionScaleDialog = 1f
    val motionScalePopover = 1f
}

private object D0Base {
    val colorAccentGraphic = Color(0xFFC96442)
    val colorBrandClay = Color(0xFFD97757)
    val colorButtonBoundary = Color(0xFFD1CFC5)
    val colorButtonPrimaryBg = Color(0xFFB5573A)
    val colorButtonPrimaryBgHover = Color(0xFFA04A2C)
    val colorButtonPrimaryBgPressed = Color(0xFF8A3F25)
    val colorButtonPrimaryText = Color(0xFFFAF9F5)
    val colorFocus = Color(0xFF2C84DB)
    val colorGray100 = Color(0xFFFAF9F5)
    val colorGray1000 = Color(0xFF000000)
    val colorGray150 = Color(0xFFF0EEE6)
    val colorGray200 = Color(0xFFE8E6DC)
    val colorGray250 = Color(0xFFE0DED3)
    val colorGray300 = Color(0xFFD1CFC5)
    val colorGray350 = Color(0xFFB0AEA5)
    val colorGray400 = Color(0xFF9C9A92)
    val colorGray450 = Color(0xFF91908A)
    val colorGray50 = Color(0xFFFFFFFF)
    val colorGray500 = Color(0xFF87867F)
    val colorGray550 = Color(0xFF73726C)
    val colorGray600 = Color(0xFF5E5D59)
    val colorGray650 = Color(0xFF3D3D3A)
    val colorGray700 = Color(0xFF31302E)
    val colorGray750 = Color(0xFF262624)
    val colorGray800 = Color(0xFF1F1E1D)
    val colorGray850 = Color(0xFF141413)
    val colorGray900 = Color(0xFF111110)
    val colorGray950 = Color(0xFF0F0F0E)
    val colorIconAccent = Color(0xFFC96442)
    val colorIconOnBrand = Color(0xFF141413)
    val colorNamedCactus = Color(0xFFBCD1CA)
    val colorNamedClay = Color(0xFFD97757)
    val colorNamedCoral = Color(0xFFEBCECE)
    val colorNamedError = Color(0xFFBF4D43)
    val colorNamedFig = Color(0xFFC46686)
    val colorNamedFocus = Color(0xFF2C84DB)
    val colorNamedHeather = Color(0xFFCBCADB)
    val colorNamedOat = Color(0xFFE3DACC)
    val colorNamedOlive = Color(0xFF788C5D)
    val colorNamedSky = Color(0xFF6A9BCC)
    val colorOverlayAccentSelected = Color(0xFFD97757).copy(alpha = 0.12f)
    val fontFamilyMono = listOf("monospace")
    val fontFamilyUi = listOf("sans-serif")
    val fontLetterSpacingNormal = 0.em
    val fontWeight350 = FontWeight(350)
    val fontWeight400 = FontWeight(400)
    val fontWeight500 = FontWeight(500)
    val fontWeight600 = FontWeight(600)
    val iconDisabledOpacity = 0.38f
    val iconHitMin = 48.dp
    val iconHitTouch = 48.dp
    val iconSizeLg = 24.dp
    val iconSizeMd = 20.dp
    val iconSizeSm = 16.dp
    val iconStrokeLg = 2.dp
    val iconStrokeMd = 1.75.dp
    val iconStrokeSm = 1.5.dp
    val iconVariantFadeEasing = CubicBezierEasing(0f, 0f, 0.58f, 1f)
    val iconViewboxStrokeLg = 2f
    val iconViewboxStrokeMd = 2.1f
    val iconViewboxStrokeSm = 2.25f
    val motionDelayTooltip = 500
    val motionDurationToastVisible = 5000
    val motionEasingEmphasis = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val motionEasingEnter = CubicBezierEasing(0f, 0f, 0.2f, 1f)
    val motionEasingExit = CubicBezierEasing(0.4f, 0f, 1f, 1f)
    val motionEasingIconVariant = CubicBezierEasing(0f, 0f, 0.58f, 1f)
    val motionEasingLinear = CubicBezierEasing(0f, 0f, 1f, 1f)
    val motionEasingStandard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val motionOpacityLoadingMin = 0.72f
    val radius2xl = 24.dp
    val radiusLg = 16.dp
    val radiusMd = 12.dp
    val radiusNone = 0.dp
    val radiusSm = 8.dp
    val radiusXl = 20.dp
    val radiusXs = 4.dp
    val sizeFloatMaxHeight = 384.dp
    val sizeFocusRingOffset = 2.dp
    val sizeFocusRingWidth = 2.dp
    val sizeGridCardMinWidth = 256.dp
    val sizeInputControlMinHeight = 40.dp
    val sizeInputRowMinHeight = 48.dp
    val sizeInputTouchTarget = 48.dp
    val sizeReadingMaxWidth = 640.dp
    val sizeShowcaseMaxWidth = 1200.dp
    val sizeStrokeWidth = 1.dp
    val sizeSwitchThumb = 20.dp
    val sizeSwitchTrackHeight = 24.dp
    val sizeSwitchTrackWidth = 44.dp
    val sizeTouchTarget = 48.dp
    val space1 = 4.dp
    val space2 = 8.dp
    val space3 = 12.dp
    val space4 = 16.dp
    val space5 = 24.dp
    val space6 = 32.dp
    val space7 = 48.dp
    val space8 = 64.dp
    val space9 = 96.dp
    val spaceFloatAnchorGap = 8.dp
    val spaceFloatEdgeSafe = 16.dp
    val spaceTooltipGap = 4.dp
    val typeArticleSectionTitleLetterSpacing = 0.em
    val typeBodyReadingLetterSpacing = 0.em
    val typeBodyReadingSizeDesktop = 17.sp
    val typeBodyReadingSizeMobile = 17.sp
    val typeBodyReadingWeight = FontWeight(400)
    val typeBodyUiFamily = listOf("sans-serif")
    val typeBodyUiLetterSpacing = 0.em
    val typeBodyUiLineHeightSp = 24.sp
    val typeBodyUiSizeDesktop = 16.sp
    val typeBodyUiSizeMobile = 16.sp
    val typeBodyUiWeight = FontWeight(400)
    val typeCaptionFamily = listOf("sans-serif")
    val typeCaptionLetterSpacing = 0.em
    val typeCaptionLineHeightSp = 20.sp
    val typeCaptionSizeDesktop = 14.sp
    val typeCaptionSizeMobile = 14.sp
    val typeCaptionWeight = FontWeight(400)
    val typeCardTitleLetterSpacing = 0.em
    val typeCardTitleLineHeightSp = 28.sp
    val typeCardTitleSizeDesktop = 22.sp
    val typeCardTitleSizeMobile = 22.sp
    val typeCardTitleWeight = FontWeight(500)
    val typeCodeFamily = listOf("monospace")
    val typeCodeLetterSpacing = 0.em
    val typeCodeLineHeightSp = 21.sp
    val typeCodeSizeDesktop = 14.sp
    val typeCodeSizeMobile = 14.sp
    val typeCodeWeight = FontWeight(400)
    val typeDisplayLLetterSpacing = 0.em
    val typeDisplayMLetterSpacing = 0.em
    val typeInlineCodeSize = 16.sp
    val typeLabelFamily = listOf("sans-serif")
    val typeLabelLetterSpacing = 0.em
    val typeLabelLineHeightSp = 20.sp
    val typeLabelSizeDesktop = 14.sp
    val typeLabelSizeMobile = 14.sp
    val typeLabelWeight = FontWeight(500)
    val typeMetaFamily = listOf("sans-serif")
    val typeMetaLetterSpacing = 0.em
    val typeMetaLineHeightSp = 16.sp
    val typeMetaSize = 11.sp
    val typeMetaWeight = FontWeight(500)
    val typePageTitleLetterSpacing = 0.em
    val typePageTitleLineHeightSp = 40.sp
    val typePageTitleSizeDesktop = 32.sp
    val typePageTitleSizeMobile = 32.sp
    val typePageTitleWeight = FontWeight(400)
    val typeSectionTitle1LetterSpacing = 0.em
    val typeSectionTitle1LineHeightSp = 32.sp
    val typeSectionTitle1SizeDesktop = 24.sp
    val typeSectionTitle1SizeMobile = 24.sp
    val typeSectionTitle1Weight = FontWeight(400)
    val typeSectionTitle2LetterSpacing = 0.em
    val typeTagSmallFamily = listOf("sans-serif")
    val typeTagSmallLetterSpacing = 0.em
    val typeTagSmallLineHeightSp = 16.sp
    val typeTagSmallSize = 12.sp
    val typeTagSmallWeight = FontWeight(500)
    val typeUiSubtitleFamily = listOf("sans-serif")
    val typeUiSubtitleLetterSpacing = 0.em
    val typeUiSubtitleLineHeightSp = 24.sp
    val typeUiSubtitleSizeDesktop = 16.sp
    val typeUiSubtitleSizeMobile = 16.sp
    val typeUiSubtitleWeight = FontWeight(500)
}

data class D0Tokens(
    val theme: D0Theme = D0Theme.Light,
    val script: D0Script = D0Script.Latin,
    val density: D0Density = D0Density.Comfortable,
    val window: D0Window = D0Window.Compact,
    val input: D0Input = D0Input.Fine,
    val motion: D0Motion = D0Motion.NoPreference
) {
    val colorAccentGraphic get() = D0Base.colorAccentGraphic
    val colorAccentLink get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorAccentLink
        D0Theme.Light -> D0ThemeLight.colorAccentLink
        D0Theme.Oled -> D0ThemeOled.colorAccentLink
    }
    val colorAccentLinkHover get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorAccentLinkHover
        D0Theme.Light -> D0ThemeLight.colorAccentLinkHover
        D0Theme.Oled -> D0ThemeOled.colorAccentLinkHover
    }
    val colorBrandClay get() = D0Base.colorBrandClay
    val colorButtonBoundary get() = D0Base.colorButtonBoundary
    val colorButtonPrimaryBg get() = D0Base.colorButtonPrimaryBg
    val colorButtonPrimaryBgHover get() = D0Base.colorButtonPrimaryBgHover
    val colorButtonPrimaryBgPressed get() = D0Base.colorButtonPrimaryBgPressed
    val colorButtonPrimaryText get() = D0Base.colorButtonPrimaryText
    val colorFocus get() = D0Base.colorFocus
    internal val colorGray100 get() = D0Base.colorGray100
    internal val colorGray1000 get() = D0Base.colorGray1000
    internal val colorGray150 get() = D0Base.colorGray150
    internal val colorGray200 get() = D0Base.colorGray200
    internal val colorGray250 get() = D0Base.colorGray250
    internal val colorGray300 get() = D0Base.colorGray300
    internal val colorGray350 get() = D0Base.colorGray350
    internal val colorGray400 get() = D0Base.colorGray400
    internal val colorGray450 get() = D0Base.colorGray450
    internal val colorGray50 get() = D0Base.colorGray50
    internal val colorGray500 get() = D0Base.colorGray500
    internal val colorGray550 get() = D0Base.colorGray550
    internal val colorGray600 get() = D0Base.colorGray600
    internal val colorGray650 get() = D0Base.colorGray650
    internal val colorGray700 get() = D0Base.colorGray700
    internal val colorGray750 get() = D0Base.colorGray750
    internal val colorGray800 get() = D0Base.colorGray800
    internal val colorGray850 get() = D0Base.colorGray850
    internal val colorGray900 get() = D0Base.colorGray900
    internal val colorGray950 get() = D0Base.colorGray950
    val colorIconAccent get() = D0Base.colorIconAccent
    val colorIconDanger get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorIconDanger
        D0Theme.Light -> D0ThemeLight.colorIconDanger
        D0Theme.Oled -> D0ThemeOled.colorIconDanger
    }
    val colorIconDisabled get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorIconDisabled
        D0Theme.Light -> D0ThemeLight.colorIconDisabled
        D0Theme.Oled -> D0ThemeOled.colorIconDisabled
    }
    val colorIconInfo get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorIconInfo
        D0Theme.Light -> D0ThemeLight.colorIconInfo
        D0Theme.Oled -> D0ThemeOled.colorIconInfo
    }
    val colorIconOnBrand get() = D0Base.colorIconOnBrand
    val colorIconPrimary get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorIconPrimary
        D0Theme.Light -> D0ThemeLight.colorIconPrimary
        D0Theme.Oled -> D0ThemeOled.colorIconPrimary
    }
    val colorIconSecondary get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorIconSecondary
        D0Theme.Light -> D0ThemeLight.colorIconSecondary
        D0Theme.Oled -> D0ThemeOled.colorIconSecondary
    }
    val colorIconSuccess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorIconSuccess
        D0Theme.Light -> D0ThemeLight.colorIconSuccess
        D0Theme.Oled -> D0ThemeOled.colorIconSuccess
    }
    val colorIconWarning get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorIconWarning
        D0Theme.Light -> D0ThemeLight.colorIconWarning
        D0Theme.Oled -> D0ThemeOled.colorIconWarning
    }
    internal val colorNamedCactus get() = D0Base.colorNamedCactus
    internal val colorNamedClay get() = D0Base.colorNamedClay
    internal val colorNamedCoral get() = D0Base.colorNamedCoral
    internal val colorNamedError get() = D0Base.colorNamedError
    internal val colorNamedFig get() = D0Base.colorNamedFig
    internal val colorNamedFocus get() = D0Base.colorNamedFocus
    internal val colorNamedHeather get() = D0Base.colorNamedHeather
    internal val colorNamedOat get() = D0Base.colorNamedOat
    internal val colorNamedOlive get() = D0Base.colorNamedOlive
    internal val colorNamedSky get() = D0Base.colorNamedSky
    val colorOverlayAccentSelected get() = D0Base.colorOverlayAccentSelected
    val colorOverlayHover get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorOverlayHover
        D0Theme.Light -> D0ThemeLight.colorOverlayHover
        D0Theme.Oled -> D0ThemeOled.colorOverlayHover
    }
    val colorOverlayPressed get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorOverlayPressed
        D0Theme.Light -> D0ThemeLight.colorOverlayPressed
        D0Theme.Oled -> D0ThemeOled.colorOverlayPressed
    }
    val colorOverlaySelected get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorOverlaySelected
        D0Theme.Light -> D0ThemeLight.colorOverlaySelected
        D0Theme.Oled -> D0ThemeOled.colorOverlaySelected
    }
    val colorOverlayStrokeFloat get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorOverlayStrokeFloat
        D0Theme.Light -> D0ThemeLight.colorOverlayStrokeFloat
        D0Theme.Oled -> D0ThemeOled.colorOverlayStrokeFloat
    }
    val colorOverlayStrokeStrong get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorOverlayStrokeStrong
        D0Theme.Light -> D0ThemeLight.colorOverlayStrokeStrong
        D0Theme.Oled -> D0ThemeOled.colorOverlayStrokeStrong
    }
    val colorOverlayStrokeWeak get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorOverlayStrokeWeak
        D0Theme.Light -> D0ThemeLight.colorOverlayStrokeWeak
        D0Theme.Oled -> D0ThemeOled.colorOverlayStrokeWeak
    }
    val colorScrim get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorScrim
        D0Theme.Light -> D0ThemeLight.colorScrim
        D0Theme.Oled -> D0ThemeOled.colorScrim
    }
    val colorShadow get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorShadow
        D0Theme.Light -> D0ThemeLight.colorShadow
        D0Theme.Oled -> D0ThemeOled.colorShadow
    }
    val colorStateHoverOnCanvas get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStateHoverOnCanvas
        D0Theme.Light -> D0ThemeLight.colorStateHoverOnCanvas
        D0Theme.Oled -> D0ThemeOled.colorStateHoverOnCanvas
    }
    val colorStateHoverOnDeepRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStateHoverOnDeepRecess
        D0Theme.Light -> D0ThemeLight.colorStateHoverOnDeepRecess
        D0Theme.Oled -> D0ThemeOled.colorStateHoverOnDeepRecess
    }
    val colorStateHoverOnFloat get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStateHoverOnFloat
        D0Theme.Light -> D0ThemeLight.colorStateHoverOnFloat
        D0Theme.Oled -> D0ThemeOled.colorStateHoverOnFloat
    }
    val colorStateHoverOnRaised get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStateHoverOnRaised
        D0Theme.Light -> D0ThemeLight.colorStateHoverOnRaised
        D0Theme.Oled -> D0ThemeOled.colorStateHoverOnRaised
    }
    val colorStateHoverOnRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStateHoverOnRecess
        D0Theme.Light -> D0ThemeLight.colorStateHoverOnRecess
        D0Theme.Oled -> D0ThemeOled.colorStateHoverOnRecess
    }
    val colorStatePressedOnCanvas get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatePressedOnCanvas
        D0Theme.Light -> D0ThemeLight.colorStatePressedOnCanvas
        D0Theme.Oled -> D0ThemeOled.colorStatePressedOnCanvas
    }
    val colorStatePressedOnDeepRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatePressedOnDeepRecess
        D0Theme.Light -> D0ThemeLight.colorStatePressedOnDeepRecess
        D0Theme.Oled -> D0ThemeOled.colorStatePressedOnDeepRecess
    }
    val colorStatePressedOnFloat get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatePressedOnFloat
        D0Theme.Light -> D0ThemeLight.colorStatePressedOnFloat
        D0Theme.Oled -> D0ThemeOled.colorStatePressedOnFloat
    }
    val colorStatePressedOnRaised get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatePressedOnRaised
        D0Theme.Light -> D0ThemeLight.colorStatePressedOnRaised
        D0Theme.Oled -> D0ThemeOled.colorStatePressedOnRaised
    }
    val colorStatePressedOnRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatePressedOnRecess
        D0Theme.Light -> D0ThemeLight.colorStatePressedOnRecess
        D0Theme.Oled -> D0ThemeOled.colorStatePressedOnRecess
    }
    val colorStateSelectedAccentOnCanvas get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStateSelectedAccentOnCanvas
        D0Theme.Light -> D0ThemeLight.colorStateSelectedAccentOnCanvas
        D0Theme.Oled -> D0ThemeOled.colorStateSelectedAccentOnCanvas
    }
    val colorStateSelectedAccentOnRaised get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStateSelectedAccentOnRaised
        D0Theme.Light -> D0ThemeLight.colorStateSelectedAccentOnRaised
        D0Theme.Oled -> D0ThemeOled.colorStateSelectedAccentOnRaised
    }
    val colorStateSelectedAccentOnRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStateSelectedAccentOnRecess
        D0Theme.Light -> D0ThemeLight.colorStateSelectedAccentOnRecess
        D0Theme.Oled -> D0ThemeOled.colorStateSelectedAccentOnRecess
    }
    val colorStateSelectedOnCanvas get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStateSelectedOnCanvas
        D0Theme.Light -> D0ThemeLight.colorStateSelectedOnCanvas
        D0Theme.Oled -> D0ThemeOled.colorStateSelectedOnCanvas
    }
    val colorStateSelectedOnDeepRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStateSelectedOnDeepRecess
        D0Theme.Light -> D0ThemeLight.colorStateSelectedOnDeepRecess
        D0Theme.Oled -> D0ThemeOled.colorStateSelectedOnDeepRecess
    }
    val colorStateSelectedOnFloat get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStateSelectedOnFloat
        D0Theme.Light -> D0ThemeLight.colorStateSelectedOnFloat
        D0Theme.Oled -> D0ThemeOled.colorStateSelectedOnFloat
    }
    val colorStateSelectedOnRaised get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStateSelectedOnRaised
        D0Theme.Light -> D0ThemeLight.colorStateSelectedOnRaised
        D0Theme.Oled -> D0ThemeOled.colorStateSelectedOnRaised
    }
    val colorStateSelectedOnRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStateSelectedOnRecess
        D0Theme.Light -> D0ThemeLight.colorStateSelectedOnRecess
        D0Theme.Oled -> D0ThemeOled.colorStateSelectedOnRecess
    }
    val colorStatusErrorBgOverlay get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusErrorBgOverlay
        D0Theme.Light -> D0ThemeLight.colorStatusErrorBgOverlay
        D0Theme.Oled -> D0ThemeOled.colorStatusErrorBgOverlay
    }
    val colorStatusErrorBgOnCanvas get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusErrorBgOnCanvas
        D0Theme.Light -> D0ThemeLight.colorStatusErrorBgOnCanvas
        D0Theme.Oled -> D0ThemeOled.colorStatusErrorBgOnCanvas
    }
    val colorStatusErrorBgOnDeepRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusErrorBgOnDeepRecess
        D0Theme.Light -> D0ThemeLight.colorStatusErrorBgOnDeepRecess
        D0Theme.Oled -> D0ThemeOled.colorStatusErrorBgOnDeepRecess
    }
    val colorStatusErrorBgOnFloat get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusErrorBgOnFloat
        D0Theme.Light -> D0ThemeLight.colorStatusErrorBgOnFloat
        D0Theme.Oled -> D0ThemeOled.colorStatusErrorBgOnFloat
    }
    val colorStatusErrorBgOnRaised get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusErrorBgOnRaised
        D0Theme.Light -> D0ThemeLight.colorStatusErrorBgOnRaised
        D0Theme.Oled -> D0ThemeOled.colorStatusErrorBgOnRaised
    }
    val colorStatusErrorBgOnRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusErrorBgOnRecess
        D0Theme.Light -> D0ThemeLight.colorStatusErrorBgOnRecess
        D0Theme.Oled -> D0ThemeOled.colorStatusErrorBgOnRecess
    }
    val colorStatusErrorIcon get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusErrorIcon
        D0Theme.Light -> D0ThemeLight.colorStatusErrorIcon
        D0Theme.Oled -> D0ThemeOled.colorStatusErrorIcon
    }
    val colorStatusErrorText get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusErrorText
        D0Theme.Light -> D0ThemeLight.colorStatusErrorText
        D0Theme.Oled -> D0ThemeOled.colorStatusErrorText
    }
    val colorStatusInfoBgOverlay get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusInfoBgOverlay
        D0Theme.Light -> D0ThemeLight.colorStatusInfoBgOverlay
        D0Theme.Oled -> D0ThemeOled.colorStatusInfoBgOverlay
    }
    val colorStatusInfoBgOnCanvas get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusInfoBgOnCanvas
        D0Theme.Light -> D0ThemeLight.colorStatusInfoBgOnCanvas
        D0Theme.Oled -> D0ThemeOled.colorStatusInfoBgOnCanvas
    }
    val colorStatusInfoBgOnDeepRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusInfoBgOnDeepRecess
        D0Theme.Light -> D0ThemeLight.colorStatusInfoBgOnDeepRecess
        D0Theme.Oled -> D0ThemeOled.colorStatusInfoBgOnDeepRecess
    }
    val colorStatusInfoBgOnFloat get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusInfoBgOnFloat
        D0Theme.Light -> D0ThemeLight.colorStatusInfoBgOnFloat
        D0Theme.Oled -> D0ThemeOled.colorStatusInfoBgOnFloat
    }
    val colorStatusInfoBgOnRaised get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusInfoBgOnRaised
        D0Theme.Light -> D0ThemeLight.colorStatusInfoBgOnRaised
        D0Theme.Oled -> D0ThemeOled.colorStatusInfoBgOnRaised
    }
    val colorStatusInfoBgOnRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusInfoBgOnRecess
        D0Theme.Light -> D0ThemeLight.colorStatusInfoBgOnRecess
        D0Theme.Oled -> D0ThemeOled.colorStatusInfoBgOnRecess
    }
    val colorStatusInfoIcon get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusInfoIcon
        D0Theme.Light -> D0ThemeLight.colorStatusInfoIcon
        D0Theme.Oled -> D0ThemeOled.colorStatusInfoIcon
    }
    val colorStatusInfoText get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusInfoText
        D0Theme.Light -> D0ThemeLight.colorStatusInfoText
        D0Theme.Oled -> D0ThemeOled.colorStatusInfoText
    }
    val colorStatusPendingBgOverlay get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusPendingBgOverlay
        D0Theme.Light -> D0ThemeLight.colorStatusPendingBgOverlay
        D0Theme.Oled -> D0ThemeOled.colorStatusPendingBgOverlay
    }
    val colorStatusPendingBgOnCanvas get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusPendingBgOnCanvas
        D0Theme.Light -> D0ThemeLight.colorStatusPendingBgOnCanvas
        D0Theme.Oled -> D0ThemeOled.colorStatusPendingBgOnCanvas
    }
    val colorStatusPendingBgOnDeepRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusPendingBgOnDeepRecess
        D0Theme.Light -> D0ThemeLight.colorStatusPendingBgOnDeepRecess
        D0Theme.Oled -> D0ThemeOled.colorStatusPendingBgOnDeepRecess
    }
    val colorStatusPendingBgOnFloat get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusPendingBgOnFloat
        D0Theme.Light -> D0ThemeLight.colorStatusPendingBgOnFloat
        D0Theme.Oled -> D0ThemeOled.colorStatusPendingBgOnFloat
    }
    val colorStatusPendingBgOnRaised get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusPendingBgOnRaised
        D0Theme.Light -> D0ThemeLight.colorStatusPendingBgOnRaised
        D0Theme.Oled -> D0ThemeOled.colorStatusPendingBgOnRaised
    }
    val colorStatusPendingBgOnRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusPendingBgOnRecess
        D0Theme.Light -> D0ThemeLight.colorStatusPendingBgOnRecess
        D0Theme.Oled -> D0ThemeOled.colorStatusPendingBgOnRecess
    }
    val colorStatusPendingIcon get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusPendingIcon
        D0Theme.Light -> D0ThemeLight.colorStatusPendingIcon
        D0Theme.Oled -> D0ThemeOled.colorStatusPendingIcon
    }
    val colorStatusPendingText get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusPendingText
        D0Theme.Light -> D0ThemeLight.colorStatusPendingText
        D0Theme.Oled -> D0ThemeOled.colorStatusPendingText
    }
    val colorStatusSuccessBgOverlay get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusSuccessBgOverlay
        D0Theme.Light -> D0ThemeLight.colorStatusSuccessBgOverlay
        D0Theme.Oled -> D0ThemeOled.colorStatusSuccessBgOverlay
    }
    val colorStatusSuccessBgOnCanvas get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusSuccessBgOnCanvas
        D0Theme.Light -> D0ThemeLight.colorStatusSuccessBgOnCanvas
        D0Theme.Oled -> D0ThemeOled.colorStatusSuccessBgOnCanvas
    }
    val colorStatusSuccessBgOnDeepRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusSuccessBgOnDeepRecess
        D0Theme.Light -> D0ThemeLight.colorStatusSuccessBgOnDeepRecess
        D0Theme.Oled -> D0ThemeOled.colorStatusSuccessBgOnDeepRecess
    }
    val colorStatusSuccessBgOnFloat get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusSuccessBgOnFloat
        D0Theme.Light -> D0ThemeLight.colorStatusSuccessBgOnFloat
        D0Theme.Oled -> D0ThemeOled.colorStatusSuccessBgOnFloat
    }
    val colorStatusSuccessBgOnRaised get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusSuccessBgOnRaised
        D0Theme.Light -> D0ThemeLight.colorStatusSuccessBgOnRaised
        D0Theme.Oled -> D0ThemeOled.colorStatusSuccessBgOnRaised
    }
    val colorStatusSuccessBgOnRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusSuccessBgOnRecess
        D0Theme.Light -> D0ThemeLight.colorStatusSuccessBgOnRecess
        D0Theme.Oled -> D0ThemeOled.colorStatusSuccessBgOnRecess
    }
    val colorStatusSuccessIcon get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusSuccessIcon
        D0Theme.Light -> D0ThemeLight.colorStatusSuccessIcon
        D0Theme.Oled -> D0ThemeOled.colorStatusSuccessIcon
    }
    val colorStatusSuccessText get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusSuccessText
        D0Theme.Light -> D0ThemeLight.colorStatusSuccessText
        D0Theme.Oled -> D0ThemeOled.colorStatusSuccessText
    }
    val colorStatusWarningBgOverlay get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusWarningBgOverlay
        D0Theme.Light -> D0ThemeLight.colorStatusWarningBgOverlay
        D0Theme.Oled -> D0ThemeOled.colorStatusWarningBgOverlay
    }
    val colorStatusWarningBgOnCanvas get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusWarningBgOnCanvas
        D0Theme.Light -> D0ThemeLight.colorStatusWarningBgOnCanvas
        D0Theme.Oled -> D0ThemeOled.colorStatusWarningBgOnCanvas
    }
    val colorStatusWarningBgOnDeepRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusWarningBgOnDeepRecess
        D0Theme.Light -> D0ThemeLight.colorStatusWarningBgOnDeepRecess
        D0Theme.Oled -> D0ThemeOled.colorStatusWarningBgOnDeepRecess
    }
    val colorStatusWarningBgOnFloat get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusWarningBgOnFloat
        D0Theme.Light -> D0ThemeLight.colorStatusWarningBgOnFloat
        D0Theme.Oled -> D0ThemeOled.colorStatusWarningBgOnFloat
    }
    val colorStatusWarningBgOnRaised get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusWarningBgOnRaised
        D0Theme.Light -> D0ThemeLight.colorStatusWarningBgOnRaised
        D0Theme.Oled -> D0ThemeOled.colorStatusWarningBgOnRaised
    }
    val colorStatusWarningBgOnRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusWarningBgOnRecess
        D0Theme.Light -> D0ThemeLight.colorStatusWarningBgOnRecess
        D0Theme.Oled -> D0ThemeOled.colorStatusWarningBgOnRecess
    }
    val colorStatusWarningIcon get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusWarningIcon
        D0Theme.Light -> D0ThemeLight.colorStatusWarningIcon
        D0Theme.Oled -> D0ThemeOled.colorStatusWarningIcon
    }
    val colorStatusWarningText get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStatusWarningText
        D0Theme.Light -> D0ThemeLight.colorStatusWarningText
        D0Theme.Oled -> D0ThemeOled.colorStatusWarningText
    }
    val colorStrokeControl get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStrokeControl
        D0Theme.Light -> D0ThemeLight.colorStrokeControl
        D0Theme.Oled -> D0ThemeOled.colorStrokeControl
    }
    val colorStrokeControlOnDeepRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStrokeControlOnDeepRecess
        D0Theme.Light -> D0ThemeLight.colorStrokeControlOnDeepRecess
        D0Theme.Oled -> D0ThemeOled.colorStrokeControlOnDeepRecess
    }
    val colorStrokeFloatOnFloat get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStrokeFloatOnFloat
        D0Theme.Light -> D0ThemeLight.colorStrokeFloatOnFloat
        D0Theme.Oled -> D0ThemeOled.colorStrokeFloatOnFloat
    }
    val colorStrokeStrongOnCanvas get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStrokeStrongOnCanvas
        D0Theme.Light -> D0ThemeLight.colorStrokeStrongOnCanvas
        D0Theme.Oled -> D0ThemeOled.colorStrokeStrongOnCanvas
    }
    val colorStrokeStrongOnDeepRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStrokeStrongOnDeepRecess
        D0Theme.Light -> D0ThemeLight.colorStrokeStrongOnDeepRecess
        D0Theme.Oled -> D0ThemeOled.colorStrokeStrongOnDeepRecess
    }
    val colorStrokeStrongOnFloat get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStrokeStrongOnFloat
        D0Theme.Light -> D0ThemeLight.colorStrokeStrongOnFloat
        D0Theme.Oled -> D0ThemeOled.colorStrokeStrongOnFloat
    }
    val colorStrokeStrongOnRaised get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStrokeStrongOnRaised
        D0Theme.Light -> D0ThemeLight.colorStrokeStrongOnRaised
        D0Theme.Oled -> D0ThemeOled.colorStrokeStrongOnRaised
    }
    val colorStrokeStrongOnRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStrokeStrongOnRecess
        D0Theme.Light -> D0ThemeLight.colorStrokeStrongOnRecess
        D0Theme.Oled -> D0ThemeOled.colorStrokeStrongOnRecess
    }
    val colorStrokeWeakOnCanvas get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStrokeWeakOnCanvas
        D0Theme.Light -> D0ThemeLight.colorStrokeWeakOnCanvas
        D0Theme.Oled -> D0ThemeOled.colorStrokeWeakOnCanvas
    }
    val colorStrokeWeakOnDeepRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStrokeWeakOnDeepRecess
        D0Theme.Light -> D0ThemeLight.colorStrokeWeakOnDeepRecess
        D0Theme.Oled -> D0ThemeOled.colorStrokeWeakOnDeepRecess
    }
    val colorStrokeWeakOnFloat get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStrokeWeakOnFloat
        D0Theme.Light -> D0ThemeLight.colorStrokeWeakOnFloat
        D0Theme.Oled -> D0ThemeOled.colorStrokeWeakOnFloat
    }
    val colorStrokeWeakOnRaised get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStrokeWeakOnRaised
        D0Theme.Light -> D0ThemeLight.colorStrokeWeakOnRaised
        D0Theme.Oled -> D0ThemeOled.colorStrokeWeakOnRaised
    }
    val colorStrokeWeakOnRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorStrokeWeakOnRecess
        D0Theme.Light -> D0ThemeLight.colorStrokeWeakOnRecess
        D0Theme.Oled -> D0ThemeOled.colorStrokeWeakOnRecess
    }
    val colorSurfaceCanvas get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorSurfaceCanvas
        D0Theme.Light -> D0ThemeLight.colorSurfaceCanvas
        D0Theme.Oled -> D0ThemeOled.colorSurfaceCanvas
    }
    val colorSurfaceDeepRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorSurfaceDeepRecess
        D0Theme.Light -> D0ThemeLight.colorSurfaceDeepRecess
        D0Theme.Oled -> D0ThemeOled.colorSurfaceDeepRecess
    }
    val colorSurfaceFloat get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorSurfaceFloat
        D0Theme.Light -> D0ThemeLight.colorSurfaceFloat
        D0Theme.Oled -> D0ThemeOled.colorSurfaceFloat
    }
    val colorSurfaceRaised get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorSurfaceRaised
        D0Theme.Light -> D0ThemeLight.colorSurfaceRaised
        D0Theme.Oled -> D0ThemeOled.colorSurfaceRaised
    }
    val colorSurfaceRecess get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorSurfaceRecess
        D0Theme.Light -> D0ThemeLight.colorSurfaceRecess
        D0Theme.Oled -> D0ThemeOled.colorSurfaceRecess
    }
    val colorTextBody get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorTextBody
        D0Theme.Light -> D0ThemeLight.colorTextBody
        D0Theme.Oled -> D0ThemeOled.colorTextBody
    }
    val colorTextSecondary get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorTextSecondary
        D0Theme.Light -> D0ThemeLight.colorTextSecondary
        D0Theme.Oled -> D0ThemeOled.colorTextSecondary
    }
    val colorTextStrong get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorTextStrong
        D0Theme.Light -> D0ThemeLight.colorTextStrong
        D0Theme.Oled -> D0ThemeOled.colorTextStrong
    }
    val colorTextWeak get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.colorTextWeak
        D0Theme.Light -> D0ThemeLight.colorTextWeak
        D0Theme.Oled -> D0ThemeOled.colorTextWeak
    }
    val fontFamilyBrand get() = when (script) {
        D0Script.Cjk -> D0ScriptCjk.fontFamilyBrand
        D0Script.Latin -> D0ScriptLatin.fontFamilyBrand
    }
    val fontFamilyEyebrow get() = when (script) {
        D0Script.Cjk -> D0ScriptCjk.fontFamilyEyebrow
        D0Script.Latin -> D0ScriptLatin.fontFamilyEyebrow
    }
    val fontFamilyMono get() = D0Base.fontFamilyMono
    val fontFamilyReading get() = when (script) {
        D0Script.Cjk -> D0ScriptCjk.fontFamilyReading
        D0Script.Latin -> D0ScriptLatin.fontFamilyReading
    }
    val fontFamilyUi get() = D0Base.fontFamilyUi
    val fontLetterSpacingNormal get() = D0Base.fontLetterSpacingNormal
    internal val fontWeight350 get() = D0Base.fontWeight350
    internal val fontWeight400 get() = D0Base.fontWeight400
    internal val fontWeight500 get() = D0Base.fontWeight500
    internal val fontWeight600 get() = D0Base.fontWeight600
    val iconDisabledOpacity get() = D0Base.iconDisabledOpacity
    val iconGapText get() = when (density) {
        D0Density.Comfortable -> D0DensityComfortable.iconGapText
        D0Density.Compact -> D0DensityCompact.iconGapText
        D0Density.Spacious -> D0DensitySpacious.iconGapText
    }
    val iconHitMin get() = D0Base.iconHitMin
    val iconHitTouch get() = D0Base.iconHitTouch
    val iconSizeLg get() = D0Base.iconSizeLg
    val iconSizeMd get() = D0Base.iconSizeMd
    val iconSizeSm get() = D0Base.iconSizeSm
    val iconStrokeLg get() = D0Base.iconStrokeLg
    val iconStrokeMd get() = D0Base.iconStrokeMd
    val iconStrokeSm get() = D0Base.iconStrokeSm
    val iconVariantFadeDuration get() = when (motion) {
        D0Motion.NoPreference -> D0MotionNoPreference.iconVariantFadeDuration
        D0Motion.Reduce -> D0MotionReduce.iconVariantFadeDuration
    }
    val iconVariantFadeEasing get() = D0Base.iconVariantFadeEasing
    val iconViewboxStrokeLg get() = D0Base.iconViewboxStrokeLg
    val iconViewboxStrokeMd get() = D0Base.iconViewboxStrokeMd
    val iconViewboxStrokeSm get() = D0Base.iconViewboxStrokeSm
    val motionDelayTooltip get() = D0Base.motionDelayTooltip
    val motionDistanceStandard get() = when (motion) {
        D0Motion.NoPreference -> D0MotionNoPreference.motionDistanceStandard
        D0Motion.Reduce -> D0MotionReduce.motionDistanceStandard
    }
    val motionDistanceSubtle get() = when (motion) {
        D0Motion.NoPreference -> D0MotionNoPreference.motionDistanceSubtle
        D0Motion.Reduce -> D0MotionReduce.motionDistanceSubtle
    }
    val motionDurationFast get() = when (motion) {
        D0Motion.NoPreference -> D0MotionNoPreference.motionDurationFast
        D0Motion.Reduce -> D0MotionReduce.motionDurationFast
    }
    val motionDurationFastExit get() = when (motion) {
        D0Motion.NoPreference -> D0MotionNoPreference.motionDurationFastExit
        D0Motion.Reduce -> D0MotionReduce.motionDurationFastExit
    }
    val motionDurationNormal get() = when (motion) {
        D0Motion.NoPreference -> D0MotionNoPreference.motionDurationNormal
        D0Motion.Reduce -> D0MotionReduce.motionDurationNormal
    }
    val motionDurationNormalExit get() = when (motion) {
        D0Motion.NoPreference -> D0MotionNoPreference.motionDurationNormalExit
        D0Motion.Reduce -> D0MotionReduce.motionDurationNormalExit
    }
    val motionDurationSlow get() = when (motion) {
        D0Motion.NoPreference -> D0MotionNoPreference.motionDurationSlow
        D0Motion.Reduce -> D0MotionReduce.motionDurationSlow
    }
    val motionDurationSlowExit get() = when (motion) {
        D0Motion.NoPreference -> D0MotionNoPreference.motionDurationSlowExit
        D0Motion.Reduce -> D0MotionReduce.motionDurationSlowExit
    }
    val motionDurationToastVisible get() = D0Base.motionDurationToastVisible
    val motionEasingEmphasis get() = D0Base.motionEasingEmphasis
    val motionEasingEnter get() = D0Base.motionEasingEnter
    val motionEasingExit get() = D0Base.motionEasingExit
    val motionEasingIconVariant get() = D0Base.motionEasingIconVariant
    val motionEasingLinear get() = D0Base.motionEasingLinear
    val motionEasingStandard get() = D0Base.motionEasingStandard
    val motionLoopLoadingPeriod get() = when (motion) {
        D0Motion.NoPreference -> D0MotionNoPreference.motionLoopLoadingPeriod
        D0Motion.Reduce -> D0MotionReduce.motionLoopLoadingPeriod
    }
    val motionOpacityLoadingMin get() = D0Base.motionOpacityLoadingMin
    val motionScaleDialog get() = when (motion) {
        D0Motion.NoPreference -> D0MotionNoPreference.motionScaleDialog
        D0Motion.Reduce -> D0MotionReduce.motionScaleDialog
    }
    val motionScalePopover get() = when (motion) {
        D0Motion.NoPreference -> D0MotionNoPreference.motionScalePopover
        D0Motion.Reduce -> D0MotionReduce.motionScalePopover
    }
    val radius2xl get() = D0Base.radius2xl
    val radiusLg get() = D0Base.radiusLg
    val radiusMd get() = D0Base.radiusMd
    val radiusNone get() = D0Base.radiusNone
    val radiusSm get() = D0Base.radiusSm
    val radiusXl get() = D0Base.radiusXl
    val radiusXs get() = D0Base.radiusXs
    val shadowHigh get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.shadowHigh
        D0Theme.Light -> D0ThemeLight.shadowHigh
        D0Theme.Oled -> D0ThemeOled.shadowHigh
    }
    val shadowLow get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.shadowLow
        D0Theme.Light -> D0ThemeLight.shadowLow
        D0Theme.Oled -> D0ThemeOled.shadowLow
    }
    val shadowNone get() = when (theme) {
        D0Theme.Dark -> D0ThemeDark.shadowNone
        D0Theme.Light -> D0ThemeLight.shadowNone
        D0Theme.Oled -> D0ThemeOled.shadowNone
    }
    val sizeControlMinHeight get() = maxOf(sizeDensityControlMinHeight, sizeInputControlMinHeight)
    val sizeDensityControlMinHeight get() = when (density) {
        D0Density.Comfortable -> D0DensityComfortable.sizeDensityControlMinHeight
        D0Density.Compact -> D0DensityCompact.sizeDensityControlMinHeight
        D0Density.Spacious -> D0DensitySpacious.sizeDensityControlMinHeight
    }
    val sizeDensityRowMinHeight get() = when (density) {
        D0Density.Comfortable -> D0DensityComfortable.sizeDensityRowMinHeight
        D0Density.Compact -> D0DensityCompact.sizeDensityRowMinHeight
        D0Density.Spacious -> D0DensitySpacious.sizeDensityRowMinHeight
    }
    val sizeFloatMaxHeight get() = D0Base.sizeFloatMaxHeight
    val sizeFocusRingOffset get() = D0Base.sizeFocusRingOffset
    val sizeFocusRingWidth get() = D0Base.sizeFocusRingWidth
    val sizeGridCardMinWidth get() = D0Base.sizeGridCardMinWidth
    val sizeInputControlMinHeight get() = D0Base.sizeInputControlMinHeight
    val sizeInputRowMinHeight get() = D0Base.sizeInputRowMinHeight
    val sizeInputTouchTarget get() = D0Base.sizeInputTouchTarget
    val sizeReadingMaxWidth get() = D0Base.sizeReadingMaxWidth
    val sizeRowMinHeight get() = maxOf(sizeDensityRowMinHeight, sizeInputRowMinHeight)
    val sizeShowcaseMaxWidth get() = D0Base.sizeShowcaseMaxWidth
    val sizeStrokeWidth get() = D0Base.sizeStrokeWidth
    val sizeSwitchThumb get() = D0Base.sizeSwitchThumb
    val sizeSwitchTrackHeight get() = D0Base.sizeSwitchTrackHeight
    val sizeSwitchTrackWidth get() = D0Base.sizeSwitchTrackWidth
    val sizeTouchTarget get() = D0Base.sizeTouchTarget
    internal val space1 get() = D0Base.space1
    internal val space2 get() = D0Base.space2
    internal val space3 get() = D0Base.space3
    internal val space4 get() = D0Base.space4
    internal val space5 get() = D0Base.space5
    internal val space6 get() = D0Base.space6
    internal val space7 get() = D0Base.space7
    internal val space8 get() = D0Base.space8
    internal val space9 get() = D0Base.space9
    val spaceCardPadding get() = when (density) {
        D0Density.Comfortable -> D0DensityComfortable.spaceCardPadding
        D0Density.Compact -> D0DensityCompact.spaceCardPadding
        D0Density.Spacious -> D0DensitySpacious.spaceCardPadding
    }
    val spaceFloatAnchorGap get() = D0Base.spaceFloatAnchorGap
    val spaceFloatEdgeSafe get() = D0Base.spaceFloatEdgeSafe
    val spaceGridGap get() = when (window) {
        D0Window.Compact -> D0WindowCompact.spaceGridGap
        D0Window.Expanded -> D0WindowExpanded.spaceGridGap
        D0Window.Large -> D0WindowLarge.spaceGridGap
        D0Window.Medium -> D0WindowMedium.spaceGridGap
    }
    val spaceGroup get() = when (density) {
        D0Density.Comfortable -> D0DensityComfortable.spaceGroup
        D0Density.Compact -> D0DensityCompact.spaceGroup
        D0Density.Spacious -> D0DensitySpacious.spaceGroup
    }
    val spaceInline get() = when (density) {
        D0Density.Comfortable -> D0DensityComfortable.spaceInline
        D0Density.Compact -> D0DensityCompact.spaceInline
        D0Density.Spacious -> D0DensitySpacious.spaceInline
    }
    val spaceItem get() = when (density) {
        D0Density.Comfortable -> D0DensityComfortable.spaceItem
        D0Density.Compact -> D0DensityCompact.spaceItem
        D0Density.Spacious -> D0DensitySpacious.spaceItem
    }
    val spacePageGutter get() = when (window) {
        D0Window.Compact -> D0WindowCompact.spacePageGutter
        D0Window.Expanded -> D0WindowExpanded.spacePageGutter
        D0Window.Large -> D0WindowLarge.spacePageGutter
        D0Window.Medium -> D0WindowMedium.spacePageGutter
    }
    val spaceRelated get() = when (density) {
        D0Density.Comfortable -> D0DensityComfortable.spaceRelated
        D0Density.Compact -> D0DensityCompact.spaceRelated
        D0Density.Spacious -> D0DensitySpacious.spaceRelated
    }
    val spaceSection get() = when (density) {
        D0Density.Comfortable -> D0DensityComfortable.spaceSection
        D0Density.Compact -> D0DensityCompact.spaceSection
        D0Density.Spacious -> D0DensitySpacious.spaceSection
    }
    val spaceTooltipGap get() = D0Base.spaceTooltipGap
    val typeArticleSectionTitleFamily get() = when (script) {
        D0Script.Cjk -> D0ScriptCjk.typeArticleSectionTitleFamily
        D0Script.Latin -> D0ScriptLatin.typeArticleSectionTitleFamily
    }
    val typeArticleSectionTitleLetterSpacing get() = D0Base.typeArticleSectionTitleLetterSpacing
    val typeBodyReadingFamily get() = when (script) {
        D0Script.Cjk -> D0ScriptCjk.typeBodyReadingFamily
        D0Script.Latin -> D0ScriptLatin.typeBodyReadingFamily
    }
    val typeBodyReadingLetterSpacing get() = D0Base.typeBodyReadingLetterSpacing
    val typeBodyReadingLineHeightSp get() = when (script) {
        D0Script.Cjk -> D0ScriptCjk.typeBodyReadingLineHeightSp
        D0Script.Latin -> D0ScriptLatin.typeBodyReadingLineHeightSp
    }
    val typeBodyReadingSizeDesktop get() = D0Base.typeBodyReadingSizeDesktop
    val typeBodyReadingSizeMobile get() = D0Base.typeBodyReadingSizeMobile
    val typeBodyReadingWeight get() = D0Base.typeBodyReadingWeight
    val typeBodyUiFamily get() = D0Base.typeBodyUiFamily
    val typeBodyUiLetterSpacing get() = D0Base.typeBodyUiLetterSpacing
    val typeBodyUiLineHeightSp get() = D0Base.typeBodyUiLineHeightSp
    val typeBodyUiSizeDesktop get() = D0Base.typeBodyUiSizeDesktop
    val typeBodyUiSizeMobile get() = D0Base.typeBodyUiSizeMobile
    val typeBodyUiWeight get() = D0Base.typeBodyUiWeight
    val typeCaptionFamily get() = D0Base.typeCaptionFamily
    val typeCaptionLetterSpacing get() = D0Base.typeCaptionLetterSpacing
    val typeCaptionLineHeightSp get() = D0Base.typeCaptionLineHeightSp
    val typeCaptionSizeDesktop get() = D0Base.typeCaptionSizeDesktop
    val typeCaptionSizeMobile get() = D0Base.typeCaptionSizeMobile
    val typeCaptionWeight get() = D0Base.typeCaptionWeight
    val typeCardTitleFamily get() = when (script) {
        D0Script.Cjk -> D0ScriptCjk.typeCardTitleFamily
        D0Script.Latin -> D0ScriptLatin.typeCardTitleFamily
    }
    val typeCardTitleLetterSpacing get() = D0Base.typeCardTitleLetterSpacing
    val typeCardTitleLineHeightSp get() = D0Base.typeCardTitleLineHeightSp
    val typeCardTitleSizeDesktop get() = D0Base.typeCardTitleSizeDesktop
    val typeCardTitleSizeMobile get() = D0Base.typeCardTitleSizeMobile
    val typeCardTitleWeight get() = D0Base.typeCardTitleWeight
    val typeCodeFamily get() = D0Base.typeCodeFamily
    val typeCodeLetterSpacing get() = D0Base.typeCodeLetterSpacing
    val typeCodeLineHeightSp get() = D0Base.typeCodeLineHeightSp
    val typeCodeSizeDesktop get() = D0Base.typeCodeSizeDesktop
    val typeCodeSizeMobile get() = D0Base.typeCodeSizeMobile
    val typeCodeWeight get() = D0Base.typeCodeWeight
    val typeDisplayLFamily get() = when (script) {
        D0Script.Cjk -> D0ScriptCjk.typeDisplayLFamily
        D0Script.Latin -> D0ScriptLatin.typeDisplayLFamily
    }
    val typeDisplayLLetterSpacing get() = D0Base.typeDisplayLLetterSpacing
    val typeDisplayMFamily get() = when (script) {
        D0Script.Cjk -> D0ScriptCjk.typeDisplayMFamily
        D0Script.Latin -> D0ScriptLatin.typeDisplayMFamily
    }
    val typeDisplayMLetterSpacing get() = D0Base.typeDisplayMLetterSpacing
    val typeEyebrowFamily get() = when (script) {
        D0Script.Cjk -> D0ScriptCjk.typeEyebrowFamily
        D0Script.Latin -> D0ScriptLatin.typeEyebrowFamily
    }
    val typeInlineCodeSize get() = D0Base.typeInlineCodeSize
    val typeLabelFamily get() = D0Base.typeLabelFamily
    val typeLabelLetterSpacing get() = D0Base.typeLabelLetterSpacing
    val typeLabelLineHeightSp get() = D0Base.typeLabelLineHeightSp
    val typeLabelSizeDesktop get() = D0Base.typeLabelSizeDesktop
    val typeLabelSizeMobile get() = D0Base.typeLabelSizeMobile
    val typeLabelWeight get() = D0Base.typeLabelWeight
    val typeMetaFamily get() = D0Base.typeMetaFamily
    val typeMetaLetterSpacing get() = D0Base.typeMetaLetterSpacing
    val typeMetaLineHeightSp get() = D0Base.typeMetaLineHeightSp
    val typeMetaSize get() = D0Base.typeMetaSize
    val typeMetaWeight get() = D0Base.typeMetaWeight
    val typePageTitleFamily get() = when (script) {
        D0Script.Cjk -> D0ScriptCjk.typePageTitleFamily
        D0Script.Latin -> D0ScriptLatin.typePageTitleFamily
    }
    val typePageTitleLetterSpacing get() = D0Base.typePageTitleLetterSpacing
    val typePageTitleLineHeightSp get() = D0Base.typePageTitleLineHeightSp
    val typePageTitleSizeDesktop get() = D0Base.typePageTitleSizeDesktop
    val typePageTitleSizeMobile get() = D0Base.typePageTitleSizeMobile
    val typePageTitleWeight get() = D0Base.typePageTitleWeight
    val typeSectionTitle1Family get() = when (script) {
        D0Script.Cjk -> D0ScriptCjk.typeSectionTitle1Family
        D0Script.Latin -> D0ScriptLatin.typeSectionTitle1Family
    }
    val typeSectionTitle1LetterSpacing get() = D0Base.typeSectionTitle1LetterSpacing
    val typeSectionTitle1LineHeightSp get() = D0Base.typeSectionTitle1LineHeightSp
    val typeSectionTitle1SizeDesktop get() = D0Base.typeSectionTitle1SizeDesktop
    val typeSectionTitle1SizeMobile get() = D0Base.typeSectionTitle1SizeMobile
    val typeSectionTitle1Weight get() = D0Base.typeSectionTitle1Weight
    val typeSectionTitle2Family get() = when (script) {
        D0Script.Cjk -> D0ScriptCjk.typeSectionTitle2Family
        D0Script.Latin -> D0ScriptLatin.typeSectionTitle2Family
    }
    val typeSectionTitle2LetterSpacing get() = D0Base.typeSectionTitle2LetterSpacing
    val typeTagSmallFamily get() = D0Base.typeTagSmallFamily
    val typeTagSmallLetterSpacing get() = D0Base.typeTagSmallLetterSpacing
    val typeTagSmallLineHeightSp get() = D0Base.typeTagSmallLineHeightSp
    val typeTagSmallSize get() = D0Base.typeTagSmallSize
    val typeTagSmallWeight get() = D0Base.typeTagSmallWeight
    val typeUiSubtitleFamily get() = D0Base.typeUiSubtitleFamily
    val typeUiSubtitleLetterSpacing get() = D0Base.typeUiSubtitleLetterSpacing
    val typeUiSubtitleLineHeightSp get() = D0Base.typeUiSubtitleLineHeightSp
    val typeUiSubtitleSizeDesktop get() = D0Base.typeUiSubtitleSizeDesktop
    val typeUiSubtitleSizeMobile get() = D0Base.typeUiSubtitleSizeMobile
    val typeUiSubtitleWeight get() = D0Base.typeUiSubtitleWeight
}

fun d0Window(width: Dp): D0Window = when {
    width >= 1200.dp -> D0Window.Large
    width >= 840.dp -> D0Window.Expanded
    width >= 600.dp -> D0Window.Medium
    else -> D0Window.Compact
}
