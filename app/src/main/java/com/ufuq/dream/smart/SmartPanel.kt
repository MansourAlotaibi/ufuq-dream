package com.ufuq.dream.smart

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.ufuq.dream.DisplaySettings
import com.ufuq.dream.AmbientTheme
import com.ufuq.dream.SettingsRepository
import java.time.Instant
import kotlin.math.roundToInt

/** Registry defines bounded, independently enabled clock and information modules. */
enum class WidgetSlot { CLOCK, INFORMATION }
data class AmbientWidget(val id: String, val priority: Int, val slot: WidgetSlot, val heightDp: Int, val enabled: (DisplaySettings) -> Boolean)
object WidgetRegistry {
    val clock = AmbientWidget("clock",100,WidgetSlot.CLOCK,0) { true }
    val prayers = AmbientWidget("prayers",80,WidgetSlot.INFORMATION,88) { it.smart.prayers }
    val weather = AmbientWidget("weather",60,WidgetSlot.INFORMATION,42) { it.smart.weather }
    val reflection = AmbientWidget("reflection",40,WidgetSlot.INFORMATION,com.ufuq.dream.reflection.ReflectionView.HEIGHT_DP) { it.smart.hasReflection }
    val football = AmbientWidget("football",30,WidgetSlot.INFORMATION,64) { it.smart.football && FootballTeams.find(it.smart.footballTeam)!=null }
    val occasion = AmbientWidget("occasion",20,WidgetSlot.CLOCK,32) { it.smart.occasion!=0 }
    val supported = listOf(clock,prayers,weather,reflection,football,occasion)
    fun enabled(settings: DisplaySettings)=supported.filter{it.enabled(settings)}.sortedByDescending{it.priority}
}
data class WidgetZones(val clockHeight: Int, val panel: Rect)
object SmartLayout {
    fun zones(width:Int,height:Int,density:Float,settings:DisplaySettings,minimumFooter:Int=0,
              quietProfile:Boolean=false,footerVisible:Boolean=true):WidgetZones {
        if(quietProfile)return place(width,height,density,if(footerVisible)36 else 0,minimumFooter=minimumFooter)
        val information=WidgetRegistry.enabled(settings).filter{it.slot==WidgetSlot.INFORMATION}
        val base=information.filterNot{it.id=="reflection"||it.id=="football"||it.id=="weather"||it.id=="occasion"}.sumOf{it.heightDp}
        return place(width,height,density,base+if(base==0)0 else 4,minimumFooter=minimumFooter)
    }
    private fun place(width:Int,height:Int,density:Float,heightDp:Int,fraction:Float=.34f,minimumFooter:Int=0):WidgetZones {
        if(heightDp==0)return WidgetZones(height,Rect())
        val bottom=(height*.94f).toInt();val reserve=maxOf((heightDp*density).toInt(),minimumFooter).coerceAtMost((height*fraction).toInt())
        val top=(bottom-reserve).coerceAtLeast(0)
        return WidgetZones((top-8*density).toInt().coerceAtLeast(1),Rect((width*.05f).toInt(),top,(width*.95f).toInt(),bottom))
    }
    fun zones(width: Int, height: Int, density: Float, prayer: Boolean, weather: Boolean): WidgetZones {
        return place(width,height,density,(if(prayer)88 else 0)+(if(weather)42 else 0)+if(prayer||weather)4 else 0)
    }
}
/** Fixed-size custom weather marks, no external icon/font asset or animation. */
class WeatherGlyph(private val code: Int, private val ink: Int, private val daylight: Boolean = true): Drawable() {
    companion object {
        fun colorFor(code:Int,daylight:Boolean):Int=when {
            code>=95->0xffffd28c.toInt()
            code in 71..77 || code in 85..86->0xffd6f5ff.toInt()
            code in 51..67 || code in 80..82->0xff8ec9ff.toInt()
            code in 45..48->0xffd3d6d2.toInt()
            code<=2 && daylight->0xffffd477.toInt()
            code<=2->0xffd0d9f5.toInt()
            else->0xffd9e1e8.toInt()
        }
    }
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=ink;strokeWidth=2f }
    override fun draw(canvas: Canvas) {
        canvas.save();canvas.translate(bounds.left.toFloat(),bounds.top.toFloat());canvas.scale(bounds.width()/32f,bounds.height()/32f)
        paint.style=Paint.Style.STROKE
        if(code<=2 && !daylight)canvas.drawArc(RectF(5f,3f,22f,21f),45f,270f,false,paint)
        if(code<=2 && daylight) { canvas.drawCircle(13f,13f,6f,paint); for(i in 0..7){ val a=i*Math.PI/4;canvas.drawLine(13+9*kotlin.math.cos(a).toFloat(),13+9*kotlin.math.sin(a).toFloat(),13+12*kotlin.math.cos(a).toFloat(),13+12*kotlin.math.sin(a).toFloat(),paint) } }
        if(code>0){paint.style=Paint.Style.FILL;canvas.drawCircle(13f,17f,6f,paint);canvas.drawCircle(20f,16f,7f,paint);canvas.drawRoundRect(7f,17f,27f,24f,4f,4f,paint)}
        if(code in 51..67 || code in 80..82){paint.style=Paint.Style.STROKE;canvas.drawLine(10f,26f,9f,30f,paint);canvas.drawLine(18f,26f,17f,30f,paint);canvas.drawLine(25f,26f,24f,30f,paint)}
        if(code in 45..48){paint.style=Paint.Style.STROKE;canvas.drawLine(5f,26f,27f,26f,paint);canvas.drawLine(8f,30f,24f,30f,paint)}
        if(code in 71..77 || code in 85..86){paint.style=Paint.Style.FILL;for(x in listOf(10f,18f,26f))canvas.drawCircle(x,28f,1.7f,paint)}
        if(code>=95){paint.style=Paint.Style.FILL;canvas.drawPath(Path().apply{moveTo(19f,21f);lineTo(13f,27f);lineTo(18f,27f);lineTo(14f,32f);lineTo(24f,24f);lineTo(19f,24f);close()},paint)}
        canvas.restore()
    }
    override fun setAlpha(alpha: Int){paint.alpha=alpha}
    override fun setColorFilter(filter: ColorFilter?){paint.colorFilter=filter}
    @Deprecated("Drawable opacity") override fun getOpacity()=PixelFormat.TRANSLUCENT
}
class SmartPanel @JvmOverloads constructor(context: Context, private val changed: () -> Unit = {}): LinearLayout(context) {
    private fun dp(n: Int)=(n*resources.displayMetrics.density).toInt()
    private val prayerProvider=PrayerProvider()
    private var prayerRevision=0
    internal val prayerApi=PrayerApiSession(context,{prayerRevision++;changed()})
    private var weatherRevision=0
    private var renderKey=""
    internal val weatherSession=WeatherSession(context,{weatherRevision++;changed()})
    private var footballRevision=0
    internal val footballSession=FootballSession(context,{footballRevision++;changed()})
    private var contentRevision=0
    internal val contentSession=com.ufuq.dream.reflection.ContentUpdateSession(context,{contentRevision++;changed()})
    private var active=false
    private fun text(size: Float)=TextView(context).apply { textSize=size;gravity=Gravity.CENTER;setTextColor(Color.WHITE);setShadowLayer(dp(3).toFloat(),0f,1f,Color.BLACK);isFocusable=false;textDirection=View.TEXT_DIRECTION_FIRST_STRONG_RTL }
    private val header=text(15f).apply { tag="prayer_header" }
    private val prayerRow=LinearLayout(context).apply { orientation=HORIZONTAL;layoutDirection=View.LAYOUT_DIRECTION_RTL }
    private val prayerLabels=(0..4).map { index -> text(17f).also { label -> label.tag="prayer_$index"; prayerRow.addView(label,LayoutParams(0,-2,1f)) } }
    private val reflectionBlock=com.ufuq.dream.reflection.ReflectionView(context).apply { tag="reflection_block";visibility=View.GONE }
    private val football=text(21f).apply { tag="football_widget";gravity=Gravity.START or Gravity.CENTER_VERTICAL;visibility=View.GONE;maxLines=3;setAutoSizeTextTypeUniformWithConfiguration(16,21,1,android.util.TypedValue.COMPLEX_UNIT_SP) }
    private val footballHeading=text(12f).apply { tag="football_heading";gravity=Gravity.START }
    private val footballCard=LinearLayout(context).apply {
        tag="football_card";orientation=VERTICAL;setPadding(dp(12),dp(8),dp(12),dp(8))
        background=null
        addView(footballHeading,LayoutParams(-1,-2))
        addView(football,LayoutParams(-1,dp(56)).apply{topMargin=dp(3)})
    }
    private val informationDivider=View(context).apply {tag="information_divider";isFocusable=false}
    internal val informationCard=LinearLayout(context).apply {
        tag="information_card";orientation=VERTICAL;isFocusable=false
        background=com.ufuq.dream.ContentBackdrop(this,intArrayOf(0x55000000,0x77000000),14,12,8,fullWidth=true)
    }
    internal val supplements=LinearLayout(context).apply {
        orientation=VERTICAL;gravity=Gravity.TOP;visibility=View.GONE;tag="supplementary_row"
        setPadding(dp(16),dp(16),dp(16),dp(16));isFocusable=false;descendantFocusability=FOCUS_BLOCK_DESCENDANTS
        background=com.ufuq.dream.ContentBackdrop(this,intArrayOf(0x00000000,0x00000000),18,16,12)
    }
    private val weather=text(15f).apply { tag="weather_reading";compoundDrawablePadding=dp(6);maxLines=1;setAutoSizeTextTypeUniformWithConfiguration(12,15,1,android.util.TypedValue.COMPLEX_UNIT_SP) }
    private val weatherRow=object:LinearLayout(context) {
        override fun onMeasure(w:Int,h:Int){
            val credit=if(weatherCredit.visibility==View.VISIBLE)weatherCredit.paint.measureText("Open-Meteo").toInt()+dp(8) else 0
            val limit=((MeasureSpec.getSize(w)*.84f).toInt()-paddingLeft-paddingRight-credit).coerceAtLeast(dp(80))
            if(weather.maxWidth!=limit)weather.maxWidth=limit
            super.onMeasure(w,h)
        }
    }.apply {
        orientation=HORIZONTAL;gravity=Gravity.CENTER;layoutDirection=View.LAYOUT_DIRECTION_RTL;tag="weather_row"
        setPadding(dp(10),dp(5),dp(10),dp(5))
        background=com.ufuq.dream.ContentBackdrop(this,intArrayOf(0x66000000,0x77000000),24,10,5)
    }
    private val weatherCredit=text(10f).apply {
        tag="weather_credit"
        text=android.text.SpannableString("Open-Meteo").apply{setSpan(object:android.text.style.URLSpan("https://open-meteo.com/"){
            override fun updateDrawState(ds:android.text.TextPaint){super.updateDrawState(ds);ds.isUnderlineText=false}
        },0,length,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)}
    }
    init {
        orientation=VERTICAL;gravity=Gravity.CENTER_VERTICAL;layoutDirection=View.LAYOUT_DIRECTION_RTL
        isFocusable=false;descendantFocusability=FOCUS_BLOCK_DESCENDANTS
        setPadding(dp(12),dp(4),dp(12),dp(4))
        background=com.ufuq.dream.ContentBackdrop(this,intArrayOf(0x05000000,0x99000000.toInt()),10,12,8)
        addView(header,LayoutParams(-1,-2));addView(prayerRow,LayoutParams(-1,-2).apply { topMargin=dp(3) })
        weatherRow.addView(weather,LayoutParams(-2,-2))
        weatherRow.addView(weatherCredit,LayoutParams(-2,-2).apply { marginStart=dp(8) })
        supplements.addView(weatherRow,LayoutParams(-2,-2).apply{gravity=Gravity.START})
        supplements.addView(informationCard,LayoutParams(-1,-2))
        informationCard.addView(footballCard,LayoutParams(-1,-2))
        informationCard.addView(informationDivider,LayoutParams(-1,dp(1).coerceAtLeast(1)).apply{marginStart=dp(12);marginEnd=dp(12);topMargin=dp(5);bottomMargin=dp(5)})
        reflectionBlock.setPadding(dp(12),dp(8),dp(12),dp(8))
        reflectionBlock.background=null
        informationCard.addView(reflectionBlock,LayoutParams(-1,-2))

    }
    internal fun alignEditorialWeather(onRight:Boolean){
        // Anchor the compact capsule to the physical outside corner, independently
        // of Arabic/English text direction. Card text still follows its locale.
        val startOnRight=supplements.layoutDirection==View.LAYOUT_DIRECTION_RTL
        (weatherRow.layoutParams as LayoutParams).gravity=if(onRight==startOnRight)Gravity.START else Gravity.END
    }
    fun start(){active=true;renderKey="";weatherSession.start();prayerApi.start();footballSession.start()}
    fun stop(){active=false;renderKey="";weatherSession.stop();prayerApi.stop();footballSession.stop();contentSession.stop()}
    fun update(now: Instant, s: DisplaySettings, theme: AmbientTheme) {
        val savedOptions=SettingsRepository(context).load().smart
        val quiet=com.ufuq.dream.NightMode.quietProfile(java.util.Date.from(now),s.nightProfile)
        val key="${s.language}:${now.epochSecond/60}:${s.smart}:$savedOptions:${s.theme}:${s.hour24}:${s.latinDigits}:$quiet:${s.nightDim}:$weatherRevision:$prayerRevision:$footballRevision:$contentRevision"
        if(key==renderKey)return
        renderKey=key
        val contentAllowed=com.ufuq.dream.reflection.ContentUpdatePolicy.consent(s.smart,savedOptions)
        if(active && contentAllowed){contentSession.start();contentSession.refresh(true)}else contentSession.stop()
        fun tr(value:String)=com.ufuq.dream.AppLanguage.text(value,s.language)
        val english=s.language=="en"
        layoutDirection=com.ufuq.dream.AppLanguage.direction(s.language)
        weatherRow.layoutDirection=layoutDirection;prayerRow.layoutDirection=layoutDirection
        listOf(header,weather).plus(prayerLabels).forEach{it.textDirection=if(english)View.TEXT_DIRECTION_FIRST_STRONG_LTR else View.TEXT_DIRECTION_FIRST_STRONG_RTL}
        val options=s.smart;visibility=if(options.prayers)View.VISIBLE else View.GONE
        fun digits(value: String)=if(s.latinDigits)value else value.map { if(it in '0'..'9') '٠'+(it-'0') else it }.joinToString("")
        val ink=com.ufuq.dream.NightMode.fade(theme.ink,com.ufuq.dream.NightMode.textFactor(java.util.Date.from(now),s.nightDim))
        listOf(header,weather,weatherCredit).plus(prayerLabels).forEach { it.setTextColor(ink);it.setLinkTextColor(ink) }
        header.visibility=if(options.prayers)View.VISIBLE else View.GONE;prayerRow.visibility=if(quiet)View.GONE else header.visibility
        if(options.prayers) {
            try {
                require(DeviceTime.valid(now.toEpochMilli()))
                val city=SaudiCities.find(options.prayerCity);val date=now.atZone(city.zoneId).toLocalDate()
                val entries:List<PrayerEntry>;val next:NextPrayer?;val source:String
                if(options.prayerSource==0){
                    val query=PrayerRequest(date,city,options.prayerMethod,options.hanafiAsr)
                    val allowed=PrayerApiConsent.allowed(options,savedOptions)
                    if(active){prayerApi.start();prayerApi.refresh(query,now.toEpochMilli(),allowed)}
                    val day=prayerApi.read(query,now.toEpochMilli())
                    entries=day?.entries.orEmpty()
                    next=day?.next(now,prayerApi.read(query.copy(date=date.plusDays(1)),now.toEpochMilli()))
                    source=if(day!=null)"" else if(!DeviceTime.valid(now.toEpochMilli()))"تحقق من تاريخ الجهاز ووقته" else
                        if(!allowed)"احفظ اختيارك لعرض المواقيت" else if(prayerApi.failed)"المواقيت غير متاحة حاليًا" else "جارٍ تحميل المواقيت"
                }else{
                    prayerApi.stop()
                    val day=prayerProvider.day(date,city,options)
                    entries=day.entries;next=prayerProvider.next(now,city,options)
                    source=""
                }
                val minutes=next?.let{(it.remaining.seconds+59)/60}
                val countdown=minutes?.let{if(english)"${it/60}h ${it%60}m" else "${it/60} س و${it%60} د"}.orEmpty()
                val remaining=next?.let{if(english)" · ${tr(it.entry.name)} in $countdown" else " · ${it.entry.name} بعد $countdown"}.orEmpty()
                val heading=digits(if(quiet)remaining.removePrefix(" · ")
                    else tr(city.arabic)+(if(source.isBlank())"" else " · ${tr(source)}")+remaining)
                if(quiet&&next==null){visibility=View.GONE;header.visibility=View.GONE}
                header.text=android.text.SpannableString(heading).apply {
                    if(countdown.isNotEmpty())setSpan(android.text.style.ForegroundColorSpan(
                        com.ufuq.dream.NightMode.fade(theme.muted,com.ufuq.dream.NightMode.textFactor(java.util.Date.from(now),s.nightDim))),
                        length-digits(countdown).length,length,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }

                if(!quiet){
                    val highlights=PrayerHighlights.at(now,entries,next)
                    val factor=com.ufuq.dream.NightMode.textFactor(java.util.Date.from(now),s.nightDim)
                    prayerLabels.forEachIndexed { i,label ->
                        label.text=entries.getOrNull(i)?.let {
                            val value="\uFFFC "+tr(it.name)+"\n\u2066"+com.ufuq.dream.TimePresentation.reading(it.instant,city.zoneId,s)+"\u2069"
                            android.text.SpannableString(value).apply {
                                val glyph=PrayerGlyph(i,com.ufuq.dream.NightMode.fade(if(i==highlights.current)theme.accent else theme.muted,factor)).apply {setBounds(0,0,dp(17),dp(17))}
                                setSpan(android.text.style.ImageSpan(glyph,android.text.style.ImageSpan.ALIGN_BASELINE),0,1,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            }
                        }?:"—"
                        label.setTextColor(when(i){
                            highlights.current -> com.ufuq.dream.NightMode.fade(theme.accent,factor)
                            else -> ink
                        })
                        val status=when(i){highlights.current->if(english)"Current" else "الحالية";highlights.next->if(english)"Next" else "القادمة";else->""}
                        label.contentDescription=listOf(label.text.toString().replace("\uFFFC","").trim(),status).filter{it.isNotBlank()}.joinToString(" · ")
                    }
                }
            } catch (_: Exception) {
                if(quiet){visibility=View.GONE;header.visibility=View.GONE}
                else{header.text=tr(if(!DeviceTime.valid(now.toEpochMilli()))"تحقق من تاريخ الجهاز ووقته" else "تعذّر التحقق من أوقات الصلاة");prayerLabels.forEach { it.text="—";it.contentDescription="—" }}
            }
        }else{prayerApi.stop()}
        reflectionBlock.visibility=if(options.hasReflection)View.VISIBLE else View.GONE
        if(reflectionBlock.visibility==View.VISIBLE) {
            try {
                val entry=com.ufuq.dream.reflection.ReflectionSelection.entry(context,now,options)
                if(entry!=null)reflectionBlock.render(entry,s.language,theme,com.ufuq.dream.NightMode.textFactor(java.util.Date.from(now),s.nightDim))
                else reflectionBlock.visibility=View.GONE
            }catch(_:Exception){reflectionBlock.unavailable(s.language,theme,com.ufuq.dream.NightMode.textFactor(java.util.Date.from(now),s.nightDim))}
        }
        football.visibility=if(options.football && FootballTeams.find(options.footballTeam)!=null)View.VISIBLE else View.GONE
        football.setTextColor(ink);football.textDirection=if(english)View.TEXT_DIRECTION_FIRST_STRONG_LTR else View.TEXT_DIRECTION_FIRST_STRONG_RTL
        if(football.visibility==View.VISIBLE) {
            if(active){footballSession.start();footballSession.refresh(options.footballTeam,now.toEpochMilli(),FootballConsent.allowed(options,savedOptions))}
            val feed=footballSession.read(options.footballTeam,now.toEpochMilli())
            val fixture=feed?.next(now)
            football.text=if(fixture!=null) {
                val zone=java.time.ZoneId.systemDefault()

                val home=FootballTeams.localized(fixture.home,s.language);val away=FootballTeams.localized(fixture.away,s.language)
                val remaining=java.time.Duration.between(now,fixture.start).toMinutes().coerceAtLeast(1)
                val countdown=if(english)"In ${remaining/1440}d ${(remaining/60)%24}h ${remaining%60}m" else "بعد ${remaining/1440} ي و${(remaining/60)%24} س و${remaining%60} د"
                // Keep the accepted two-line card budget. Details rotate once per minute,
                // sharing the same slot rather than shrinking the clock or religious text.
                val details=listOf(
                    android.text.BidiFormatter.getInstance(!english).unicodeWrap(com.ufuq.dream.TimePresentation.reading(fixture.start,zone,s,true)),
                    digits(countdown),
                    fixture.competition.takeIf{it.isNotBlank()}?.let{android.text.BidiFormatter.getInstance(!english).unicodeWrap(FootballTeams.competition(it,s.language))}
                ).filterNotNull()
                val detail=details[Math.floorMod(now.epochSecond/60,details.size.toLong()).toInt()]
                "${android.text.BidiFormatter.getInstance(!english).unicodeWrap(home)} × ${android.text.BidiFormatter.getInstance(!english).unicodeWrap(away)}\n$detail"+(if(!feed.fresh(now.toEpochMilli()))" · ${tr("جدول محفوظ")}" else "")
            }else tr(when {
                !DeviceTime.valid(now.toEpochMilli())->"تحقق من تاريخ الجهاز ووقته"
                !FootballConsent.allowed(options,savedOptions)->"احفظ فريقك لعرض المباراة"
                footballSession.loading->"جارٍ تحميل المباراة القادمة"
                feed!=null->"لا توجد مباراة قادمة متاحة"
                else->"المباراة القادمة غير متاحة حاليًا"
            })
        }else footballSession.stop()
        // Teams are the headline; competition/date/countdown is a quieter secondary line.
        val fixtureText=football.text.toString()
        val detailStart=(fixtureText.indexOf('\n')+1).coerceAtLeast(0)
        if(detailStart<fixtureText.length){
            football.text=android.text.SpannableString(fixtureText).apply {
                setSpan(android.text.style.RelativeSizeSpan(.72f),detailStart,length,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(android.text.style.ForegroundColorSpan(com.ufuq.dream.NightMode.fade(theme.muted,com.ufuq.dream.NightMode.textFactor(java.util.Date.from(now),s.nightDim))),detailStart,length,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        footballCard.visibility=football.visibility
        footballCard.layoutDirection=layoutDirection
        footballHeading.text=tr("المباراة القادمة")
        footballHeading.setTextColor(com.ufuq.dream.NightMode.fade(theme.accent,com.ufuq.dream.NightMode.textFactor(java.util.Date.from(now),s.nightDim)))
        informationCard.visibility=if(football.visibility==View.VISIBLE||reflectionBlock.visibility==View.VISIBLE)View.VISIBLE else View.GONE
        informationCard.layoutDirection=layoutDirection
        informationDivider.visibility=if(football.visibility==View.VISIBLE&&reflectionBlock.visibility==View.VISIBLE)View.VISIBLE else View.GONE
        informationDivider.setBackgroundColor(com.ufuq.dream.NightMode.fade((theme.muted and 0x00ffffff) or 0x38000000,com.ufuq.dream.NightMode.textFactor(java.util.Date.from(now),s.nightDim)))
        (informationCard.layoutParams as LayoutParams).topMargin=if(options.weather)dp(10) else 0
        supplements.layoutDirection=layoutDirection
        supplements.visibility=if(options.weather||reflectionBlock.visibility==View.VISIBLE||football.visibility==View.VISIBLE)View.VISIBLE else View.GONE
        weatherRow.visibility=if(options.weather)View.VISIBLE else View.GONE
        weather.visibility=weatherRow.visibility;weatherCredit.visibility=weather.visibility
        if(!options.weather) { weatherSession.stop();if(active)weatherSession.start();return }
        val city=SaudiCities.find(options.weatherCity);val millis=now.toEpochMilli()
        val policy=WeatherConsent.policy(options,savedOptions)
        val permitted=policy!=null
        if(active&&policy!=null)weatherSession.refresh(city,millis,policy.intervalMinutes,true)
        val reading=weatherSession.reading(city,millis)?.takeUnless{it.stale(millis)}
        weatherCredit.visibility=if(reading!=null)View.VISIBLE else View.GONE
        // Never fabricate weather values, even in a staged preview.
        val status=when {
            !DeviceTime.valid(millis)->"تحقق من تاريخ الجهاز ووقته"
            reading!=null->""
            !permitted->"احفظ اختيارك لعرض الطقس"
            weatherSession.loading->"جارٍ تحميل الطقس"
            else->"الطقس غير متاح حاليًا"
        }
        val temperature=if(reading!=null)"\u2066${reading.temperature(options.fahrenheit).roundToInt()}°${if(options.fahrenheit){if(english)"F" else "ف"} else {if(english)"C" else "م"}}\u2069 · ${tr(WeatherParsing.condition(reading.code))}" else ""
        weather.text=digits(listOf(tr(city.arabic),temperature,tr(status)).filter{it.isNotBlank()}.joinToString(" · "))
        if(reading!=null)weather.setCompoundDrawablesRelative(WeatherGlyph(reading.code,com.ufuq.dream.NightMode.fade(WeatherGlyph.colorFor(reading.code,reading.daylight),com.ufuq.dream.NightMode.textFactor(java.util.Date.from(now),s.nightDim)),reading.daylight).apply { setBounds(0,0,dp(20),dp(20)) },null,null,null)
        else weather.setCompoundDrawablesRelative(null,null,null,null)
    }
}
