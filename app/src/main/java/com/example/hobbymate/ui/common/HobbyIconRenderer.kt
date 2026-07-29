package com.example.hobbymate.ui.common

import android.widget.TextView
import androidx.annotation.DrawableRes
import com.example.hobbymate.R
import com.example.hobbymate.model.HobbyIconStyle
import com.example.hobbymate.model.HobbyProfile
import com.example.hobbymate.model.Hobby

fun TextView.renderHobbyIcon(profile: HobbyProfile) {
    text = profile.icon
    setBackgroundResource(profile.iconStyle.backgroundRes)
}

fun TextView.renderHobbyIcon(hobby: Hobby) {
    val style = when (hobby.categoryLabel) {
        "운동/피트니스" -> HobbyIconStyle.RUNNING
        "음악" -> HobbyIconStyle.MUSIC
        "미술/공예" -> HobbyIconStyle.ART
        "요리/베이킹" -> HobbyIconStyle.COOKING
        "사진/영상" -> HobbyIconStyle.PHOTOGRAPHY
        "글쓰기/독서" -> HobbyIconStyle.READING
        "댄스/퍼포먼스" -> HobbyIconStyle.DANCE
        "홈/라이프스타일" -> HobbyIconStyle.PLANT
        "웰니스/마인드" -> HobbyIconStyle.YOGA
        else -> HobbyIconStyle.TRAVEL
    }
    text = style.emoji
    setBackgroundResource(style.backgroundRes)
}

@get:DrawableRes
private val HobbyIconStyle.backgroundRes: Int
    get() = when (this) {
        HobbyIconStyle.RUNNING -> R.drawable.bg_hobby_icon_running
        HobbyIconStyle.MUSIC -> R.drawable.bg_hobby_icon_music
        HobbyIconStyle.ART -> R.drawable.bg_hobby_icon_art
        HobbyIconStyle.COOKING -> R.drawable.bg_hobby_icon_cooking
        HobbyIconStyle.PHOTOGRAPHY -> R.drawable.bg_hobby_icon_photography
        HobbyIconStyle.READING -> R.drawable.bg_hobby_icon_reading
        HobbyIconStyle.DANCE -> R.drawable.bg_hobby_icon_dance
        HobbyIconStyle.PLANT -> R.drawable.bg_hobby_icon_plant
        HobbyIconStyle.TRAVEL -> R.drawable.bg_hobby_icon_travel
        HobbyIconStyle.YOGA -> R.drawable.bg_hobby_icon_yoga
    }
