package ir.enginplus.tahavol365
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
internal data class AppThemeOption(val id:String,val title:String,val primary:Color,val secondary:Color,val background:Color,val surface:Color,val accent:Color)
internal val appThemes=listOf(
AppThemeOption("green","سبز طبیعت",Color(0xFF236B52),Color(0xFFDCEFE3),Color(0xFFF1F7F2),Color.White,Color(0xFF2E8B57)),
AppThemeOption("blue","آبی آرامش",Color(0xFF245A91),Color(0xFFDCEBFA),Color(0xFFF1F6FC),Color.White,Color(0xFF3985C8)),
AppThemeOption("purple","بنفش خلاقیت",Color(0xFF69448E),Color(0xFFEDE2F7),Color(0xFFF7F3FA),Color.White,Color(0xFF9A6BC5)),
AppThemeOption("sunset","نارنجی انرژی",Color(0xFF9A4F22),Color(0xFFF9E4D5),Color(0xFFFCF5EF),Color.White,Color(0xFFE58A42)),
AppThemeOption("dark","ذغالی لوکس",Color(0xFF3D4652),Color(0xFFE2E5E9),Color(0xFFF0F1F3),Color.White,Color(0xFF687789)))
internal fun themeById(id:String)=appThemes.firstOrNull{it.id==id}?:appThemes.first()
internal fun schemeForTheme(t:AppThemeOption):ColorScheme=lightColorScheme(primary=t.primary,onPrimary=Color.White,primaryContainer=t.secondary,onPrimaryContainer=Color(0xFF20252A),secondary=t.accent,onSecondary=Color.White,secondaryContainer=t.secondary,onSecondaryContainer=Color(0xFF20252A),tertiary=t.accent,tertiaryContainer=t.secondary,onTertiaryContainer=Color(0xFF20252A),background=t.background,surface=t.surface,surfaceVariant=t.secondary,onSurface=Color(0xFF20252A),onSurfaceVariant=Color(0xFF555D66))
