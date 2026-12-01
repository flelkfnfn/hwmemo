package com.magammemo.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.magammemo.app.domain.Urgency
import com.magammemo.app.ui.theme.Brand
import com.magammemo.app.ui.theme.Spacing
import com.magammemo.app.ui.theme.urgencyColors

/** 화면 맨 위 제목. 과제 화면은 위에 오늘 날짜를 함께 쓴다. */
@Composable
fun PageHeader(title: String, date: String? = null, modifier: Modifier = Modifier) {
    Column(modifier.padding(top = 28.dp)) {
        if (date != null) {
            Text(date, style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold), color = Brand.textNeutral)
        }
        Text(title, style = TextStyle(fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold), color = Brand.textStrong)
    }
}

/** 목록의 정사각 D-day 배지. */
@Composable
fun DDayBadge(label: String, urgency: Urgency, modifier: Modifier = Modifier) {
    val (container, content) = urgencyColors(urgency)
    Box(
        modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = content,
            textAlign = TextAlign.Center,
            maxLines = 1,
            style = TextStyle(fontSize = if (label.length > 3) 13.sp else 14.sp, fontWeight = FontWeight.ExtraBold),
        )
    }
}

/** 둥근 꼬리표 (대표 카드의 "가장 가까운 마감", D-day 등). */
@Composable
fun Pill(text: String, container: Color, content: Color) {
    Text(
        text,
        color = content,
        style = TextStyle(fontSize = 12.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold),
        modifier = Modifier.clip(CircleShape).background(container).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** 제출 조건 꼬리표. 흰 바탕에 얇은 테두리. */
@Composable
fun ConditionTag(text: String, muted: Boolean = false) {
    val shape = RoundedCornerShape(8.dp)
    Text(
        text,
        color = if (muted) Brand.textNeutral else Brand.textNormal,
        style = TextStyle(fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
        maxLines = 1,
        modifier = Modifier
            .clip(shape)
            .then(if (muted) Modifier else Modifier.background(Brand.white).border(1.dp, Brand.lineStrong, shape))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

/** 묶음 제목과 개수. 마감 지남은 빨간 개수. */
@Composable
fun GroupHeader(title: String, count: Int, warning: Boolean = false, modifier: Modifier = Modifier) {
    Row(modifier.padding(top = 32.dp, bottom = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = TextStyle(fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold), color = Brand.textStrong)
        Spacer(Modifier.width(6.dp))
        Count(count, warning)
    }
}

@Composable
fun Count(count: Int, warning: Boolean = false) {
    Text(
        count.toString(),
        color = if (warning) Brand.redStrong else Brand.textNeutral,
        textAlign = TextAlign.Center,
        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (warning) Brand.redWeak else Brand.grayWeak)
            .defaultMinSize(minWidth = 22.dp)
            .padding(horizontal = 6.dp, vertical = 1.dp),
    )
}

/** 동그란 완료 체크. 누를 수 있는 영역은 48dp. */
@Composable
fun CheckCircleButton(checked: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = if (checked) "완료 취소" else "제출 완료" },
    ) {
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .then(
                    if (checked) Modifier.background(Brand.greenStrong)
                    else Modifier.border(2.dp, Brand.gray80, CircleShape),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Icon(Icons.Default.Check, null, tint = Brand.white, modifier = Modifier.size(16.dp))
        }
    }
}

/** 편집 시트의 둥근 선택 칩. 선택되면 연한 민트 바탕. */
@Composable
fun PillChip(
    text: String,
    selected: Boolean,
    onClick: (() -> Unit)?,
    onRemove: (() -> Unit)? = null,
    ghost: Boolean = false,
) {
    val container = when {
        selected -> Brand.greenWeak
        ghost -> Color.Transparent
        else -> Brand.white
    }
    val content = when {
        selected -> Brand.green30
        ghost -> Brand.textNeutral
        else -> Brand.textNormal
    }
    val border = if (selected || ghost) null else BorderStroke(1.dp, Brand.lineStrong)
    val modifier = Modifier.semantics {
        this.selected = selected
        role = Role.Button
    }
    val body: @Composable () -> Unit = {
        Row(
            Modifier.defaultMinSize(minHeight = 36.dp).padding(start = 12.dp, end = if (onRemove != null) 4.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text, style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold))
            if (onRemove != null) {
                IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, "$text 삭제", tint = Brand.greenStrong, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
    if (onClick != null) {
        Surface(onClick = onClick, shape = CircleShape, color = container, contentColor = content, border = border, modifier = modifier) { body() }
    } else {
        Surface(shape = CircleShape, color = container, contentColor = content, border = border, modifier = modifier) { body() }
    }
}

/** 로고 표시. 진한 녹색 사각형 안의 체크. */
@Composable
fun BrandMark(size: Int = 20) {
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.3f).dp)).background(Brand.greenStrong),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Default.Check, null, tint = Brand.white, modifier = Modifier.size((size * 0.65f).dp))
    }
}

/** 내용이 없을 때 보이는 회색 상자. */
@Composable
fun EmptyBox(title: String, detail: String? = null, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Brand.layer2)
            .padding(horizontal = Spacing.page, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(title, style = TextStyle(fontSize = 17.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold), color = Brand.textStrong, textAlign = TextAlign.Center)
        if (detail != null) {
            Text(detail, style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp), color = Brand.textNeutral, textAlign = TextAlign.Center)
        }
    }
}
