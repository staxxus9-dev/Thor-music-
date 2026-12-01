package com.thorplayer.app

import android.content.Context
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView

/** Carrusel de portadas de la pantalla de inicio: la canción elegida se ve más grande y con borde azul. */
class HomeAdapter(
    private val ctx: Context,
    private val onClick: (Int) -> Unit
) : RecyclerView.Adapter<HomeAdapter.VH>() {

    var songs: List<LocalSong> = emptyList()
    var selected = 0

    class VH(val root: FrameLayout, val img: ImageView) : RecyclerView.ViewHolder(root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val root = FrameLayout(ctx).apply {
            layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        val img = ImageView(ctx).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, ctx.dp(14).toFloat())
                }
            }
            clipToOutline = true
        }
        val lp = FrameLayout.LayoutParams(ctx.dp(130), ctx.dp(130), Gravity.CENTER_VERTICAL)
        lp.marginEnd = ctx.dp(14)
        root.addView(img, lp)
        return VH(root, img)
    }

    override fun getItemCount(): Int = songs.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val song = songs[position]
        val isSelected = position == selected

        val size = ctx.dp(if (isSelected) 184 else 130)
        val lp = holder.img.layoutParams as FrameLayout.LayoutParams
        lp.width = size
        lp.height = size
        holder.img.layoutParams = lp
        holder.img.invalidateOutline()

        holder.img.foreground = if (isSelected) {
            GradientDrawable().apply {
                setStroke(ctx.dp(3), Color.parseColor("#2D9CDB"))
                cornerRadius = ctx.dp(14).toFloat()
            }
        } else {
            null
        }

        val path = song.file.path
        holder.img.tag = path
        holder.img.setImageResource(R.drawable.ic_album_placeholder)
        Covers.load(song.file) { bmp ->
            if (bmp != null && holder.img.tag == path) holder.img.setImageBitmap(bmp)
        }

        holder.root.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos != RecyclerView.NO_POSITION) onClick(pos)
        }
    }
}
