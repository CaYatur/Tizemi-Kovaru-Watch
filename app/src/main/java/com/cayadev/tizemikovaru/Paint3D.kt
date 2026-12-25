package com.cayadev.tizemikovaru

import android.content.res.AssetManager
import android.graphics.BitmapFactory
import android.opengl.GLES30.*
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Colours of the materials per outfit, taken from the author's model code. */
class Outfit3D(
    val skin: Int, val siyah: Int, val sort: Int, val orgu: Int, val beyaz: Int, val kirmizi: Int, val metal: Int, val isik: Int,
    val hair: IntArray, val iris: IntArray?, val extra: String
) {
    fun of(material: String): Int = when (material) {
        "ten" -> skin; "siyah" -> siyah; "sort" -> sort; "orgu" -> orgu; "beyaz" -> beyaz; "kirmizi" -> kirmizi
        "metal" -> metal; "isik", "cam" -> isik; "hair" -> hair[0]; else -> 0xFFFFFF
    }

    companion object {
        private val kovaru = mapOf(
            Look.STAGE to Outfit3D(0xf9d9c4, 0x23252d, 0x434754, 0xefe9de, 0xf6f1e8, 0xf2a516, 0xd3d6dd, 0xffc64a,
                intArrayOf(0xe9dcc8, 0x9c8f88, 0x2b2931, 0xfffdf6), null, ""),
            Look.MIDNIGHT to Outfit3D(0xefcabb, 0x1a2140, 0x2b3156, 0x8f9ad6, 0xcfd6ff, 0x5fd0ff, 0xc5cdf0, 0x8fe0ff,
                intArrayOf(0x8fa5e6, 0x4a5aa6, 0x1a2040, 0xdfe8ff), intArrayOf(0x14336e, 0x8fd8ff), ""),
            Look.DAYLIGHT to Outfit3D(0xf7d3b4, 0xb98f5f, 0x54623f, 0xfff6e4, 0xfffaf0, 0xd9643a, 0xe6dcc8, 0xffb45e,
                intArrayOf(0xc98c52, 0x8a5636, 0x4a2c20, 0xffe0b4), intArrayOf(0x3d4a18, 0xc8d67a), ""),
            Look.NEON to Outfit3D(0xeec7b0, 0x0f1115, 0x1d2027, 0x2a2f39, 0xdfe6ea, 0xff5fb0, 0x8d94a3, 0xff86c6,
                intArrayOf(0xff86c4, 0x7a3266, 0x181a21, 0xffd9ee), intArrayOf(0x6b1550, 0xff9fd6), ""),
            Look.GOLD to Outfit3D(0xf4cfb5, 0x17443f, 0x23322f, 0xfff7e6, 0xfff7e6, 0xd9a02e, 0xffdf8f, 0xffd35c,
                intArrayOf(0xe6c27a, 0x8a5c30, 0x2e221e, 0xfff0c8), intArrayOf(0x6e4208, 0xffd76a), "")
        )
        private val tizemi = mapOf(
            Look.STAGE to Outfit3D(0xfddcc8, 0x1d1c24, 0x1d1c24, 0x1d1c24, 0xfbf8f7, 0xe8213c, 0xb3bacb, 0xff5a45,
                intArrayOf(0x332b47, 0x8f1738, 0xf02a48, 0xb9a8dc), null, ""),
            Look.MIDNIGHT to Outfit3D(0xf8d8cc, 0x171a33, 0x171a33, 0x171a33, 0x2c3158, 0x9b7bff, 0xc9cdf0, 0xb9a2ff,
                intArrayOf(0xdfe2f2, 0xbcb6ea, 0x7d5fe6, 0xffffff), intArrayOf(0x2a1a6b, 0xb7a4ff), "vizor"),
            Look.DAYLIGHT to Outfit3D(0xfddcc6, 0x3d5a80, 0x3d5a80, 0x3d5a80, 0xfffaf0, 0xff8a5c, 0xe8dcc6, 0xffc56b,
                intArrayOf(0x6b3f2a, 0xb06a3e, 0xf2b277, 0xffe2bd), intArrayOf(0x1f4f74, 0x8fd6f0), "kurdele"),
            Look.NEON to Outfit3D(0xf7d3c1, 0x101216, 0x101216, 0x101216, 0x23262f, 0xc8f53a, 0x8d94a3, 0xd8ff52,
                intArrayOf(0x263036, 0x2f5228, 0xc0f032, 0x9cc4aa), intArrayOf(0x2c5a10, 0xe3ff7a), "kulak"),
            Look.GOLD to Outfit3D(0xfbdac6, 0x5b1a2a, 0x5b1a2a, 0x5b1a2a, 0xfff8ea, 0xd9a02e, 0xffdf8f, 0xffd35c,
                intArrayOf(0x6a2036, 0xa3472f, 0xf4c04e, 0xe8a08a), intArrayOf(0x7a3d08, 0xffd76a), "kurdele")
        )
        fun of(hero: Hero, outfit: String): Outfit3D = (if (hero == Hero.KOVARU) kovaru else tizemi).getValue(Look.outfitOrDefault(outfit))

        /** How much of each colour is left in the shade. */
        fun shade(hero: Hero, material: String): FloatArray {
            val k = hero == Hero.KOVARU
            return when (material) {
                "ten" -> if (k) floatArrayOf(0.89f, 0.775f, 0.77f) else floatArrayOf(0.955f, 0.80f, 0.765f)
                "beyaz" -> if (k) floatArrayOf(0.72f, 0.68f, 0.80f) else floatArrayOf(0.835f, 0.82f, 0.92f)
                "siyah" -> if (k) floatArrayOf(0.46f, 0.42f, 0.58f) else floatArrayOf(0.55f, 0.52f, 0.66f)
                "sort" -> if (k) floatArrayOf(0.52f, 0.49f, 0.64f) else floatArrayOf(0.55f, 0.52f, 0.66f)
                "orgu" -> if (k) floatArrayOf(0.74f, 0.69f, 0.76f) else floatArrayOf(0.60f, 0.56f, 0.70f)
                "kirmizi" -> if (k) floatArrayOf(0.70f, 0.46f, 0.42f) else floatArrayOf(0.72f, 0.42f, 0.58f)
                "metal" -> floatArrayOf(0.5f, 0.5f, 0.62f)
                "isik" -> floatArrayOf(1f, 0.7f, 0.7f)
                "hair" -> floatArrayOf(0.6f, 0.6f, 0.6f)
                else -> floatArrayOf(0.6f, 0.55f, 0.65f)
            }
        }
    }
}

/**
 * Draws one model with OpenGL ES 3.0 in the author's cartoon style: two tones of light, dark outlines, a glint
 * on the hair, and eyes and mouth as pictures on the face. Lives on the drawing thread of [Stage3D].
 */
class Paint3D(assets: AssetManager) {
    private class Program(val id: Int) {
        private val at = HashMap<String, Int>()
        fun u(name: String): Int = at.getOrPut(name) { glGetUniformLocation(id, name) }
    }

    private val solid = program("")
    private val hair = program("#define HAIR 1\n")
    private val face = program("#define FACE 1\n")
    private val outline = program("#define OUTLINE 1\n")

    /** A model on the graphics card. */
    inner class Body(assets: AssetManager, val hero: Hero, val model: Model3D) {
        private val buffers = IntArray(2)
        private val arrays = IntArray(2)
        private val eyes = arrayOf(texture(assets, "3d/goz_${hero.id}.webp"), texture(assets, "3d/goz_${hero.id}_mini.webp"))
        private val mouths = arrayOf(texture(assets, "3d/agiz_${hero.id}.webp"), texture(assets, "3d/agiz_${hero.id}_mini.webp"))
        private val hairMap = texture(assets, "3d/sac_${hero.id}.webp")
        /** Three texels a bone. A texture, because some drivers count a uniform block against their 256 uniform vectors. */
        private val boneMap = IntArray(1)
        private val boneBytes: java.nio.FloatBuffer = ByteBuffer.allocateDirect(model.joints.size * 48).order(ByteOrder.nativeOrder()).asFloatBuffer()
        /** Tizemi's newer design is lit brighter, with thinner lines, than Kovaru. */
        private val bright = hero == Hero.TIZEMI
        /** Outer parts first, hair last: whatever the hair covers, the eyes must not shine through. */
        private val solids = model.draws.filter { name(it) !in listOf("goz", "agiz", "cam") }.sortedBy { if (name(it) == "hair") 1 else 0 }
        private val decals = listOf("goz", "agiz").flatMap { n -> model.draws.filter { name(it) == n } }
        private val glass = model.draws.filter { name(it) == "cam" }
        private val faceLine = model.joints[model.joint("head")].p[1] - 0.012f - 0.075f

        private fun name(d: Model3D.Draw) = Model3D.MATERIALS[d.material]

        init {
            glGenBuffers(2, buffers, 0)
            glGenVertexArrays(2, arrays, 0)
            glBindBuffer(GL_ARRAY_BUFFER, buffers[0])
            glBufferData(GL_ARRAY_BUFFER, model.vertexCount * Model3D.STRIDE, model.vertices.position(0), GL_STATIC_DRAW)
            for (small in 0..1) {
                glBindVertexArray(arrays[small])
                glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, buffers[1])
                if (small == 0) glBufferData(GL_ELEMENT_ARRAY_BUFFER, model.indexCount * 2, model.indices.position(0), GL_STATIC_DRAW)
                for (i in 0..5) glEnableVertexAttribArray(i)
                glVertexAttribPointer(0, 3, GL_UNSIGNED_SHORT, true, Model3D.STRIDE, small * 6)
                glVertexAttribPointer(1, 4, GL_BYTE, true, Model3D.STRIDE, 12)
                glVertexAttribIPointer(2, 4, GL_UNSIGNED_BYTE, Model3D.STRIDE, 16)
                glVertexAttribPointer(3, 4, GL_UNSIGNED_BYTE, true, Model3D.STRIDE, 20)
                glVertexAttribPointer(4, 2, GL_UNSIGNED_SHORT, true, Model3D.STRIDE, 24)
                glVertexAttribPointer(5, 2, GL_UNSIGNED_BYTE, true, Model3D.STRIDE, 28)
            }
            glBindVertexArray(0)
            glGenTextures(1, boneMap, 0)
            glBindTexture(GL_TEXTURE_2D, boneMap[0])
            glTexStorage2D(GL_TEXTURE_2D, 1, GL_RGBA32F, 3, model.joints.size)
            for (k in listOf(GL_TEXTURE_MIN_FILTER, GL_TEXTURE_MAG_FILTER)) glTexParameteri(GL_TEXTURE_2D, k, GL_NEAREST)
            check()
        }

        fun draw(a: Actor3D, f: Frame3D) {
            val small = if (f.small) 1 else 0
            val look = Outfit3D.of(hero, f.outfit)
            glEnable(GL_DEPTH_TEST); glDepthFunc(GL_LEQUAL); glDepthMask(true)
            glDisable(GL_BLEND)
            glEnable(GL_STENCIL_TEST); glStencilMask(255); glStencilOp(GL_KEEP, GL_KEEP, GL_REPLACE)
            glClearColor(0f, 0f, 0f, 0f); glClearDepthf(1f); glClearStencil(0)
            glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT or GL_STENCIL_BUFFER_BIT)
            boneBytes.clear(); boneBytes.put(a.bones); boneBytes.flip()
            glActiveTexture(GL_TEXTURE1); glBindTexture(GL_TEXTURE_2D, boneMap[0])
            glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, 3, model.joints.size, GL_RGBA, GL_FLOAT, boneBytes)
            glBindVertexArray(arrays[small])

            fun visible(d: Model3D.Draw) = d.extra == 0 || Model3D.EXTRAS[d.extra] == look.extra
            for (d in solids) if (visible(d)) {
                val isHair = name(d) == "hair"
                val p = if (isHair) hair else solid
                begin(p, a)
                material(p, d, look, f)
                glStencilFunc(GL_ALWAYS, if (isHair) 1 else 0, 255)
                glDisable(GL_CULL_FACE)
                range(d)
            }
            // outlines: the back of a slightly blown-up body
            begin(outline, a)
            glUniform1f(outline.u("uOut"), (if (f.small) 0.0085f else 0.0070f) * if (bright) 0.75f else 1f)
            glEnable(GL_CULL_FACE); glCullFace(GL_FRONT)
            for (d in solids) if (visible(d) && name(d) != "isik") {
                material(outline, d, look, f)
                glStencilFunc(GL_ALWAYS, if (name(d) == "hair") 1 else 0, 255)
                range(d)
            }
            // eyes and mouth
            glEnable(GL_BLEND); glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA)
            glDepthMask(false); glStencilMask(0)
            begin(face, a)
            glCullFace(GL_BACK)
            glStencilFunc(GL_NOTEQUAL, 1, 255)
            for (d in decals) {
                val eye = name(d) == "goz"
                val cell = if (eye) a.eyes.ordinal else a.mouth.ordinal
                glUniform2f(face.u("uOff"), cell % 4 * 0.25f, cell / 4 * 0.25f)
                glUniform1f(face.u("uFlat"), if (f.small) 1f else 0f)
                glUniform1f(face.u("uNear"), if (!f.small) 0.0075f else if (eye) 0.055f else 0.035f)
                val inside = mouthInside(hero, a.mouth)
                fun cut(v: Int) = if (v > 0) (384 - v) * 0.000140625f else 0f
                glUniform4f(face.u("uMo"), if (inside == null) 0f else cut(inside[0]), if (inside == null) 0f else cut(inside[1]), 0f, if (!eye && !f.small) 1f else 0f)
                glUniform1f(face.u("uIr"), if (eye && look.iris != null) 1f else 0f)
                look.iris?.let { color(face.u("uI0"), it[0]); color(face.u("uI1"), it[1]) }
                glUniform2f(face.u("uEye"), if (hero == Hero.KOVARU) 268f else 278f, if (hero == Hero.KOVARU) 112f else 130f)
                glUniform1f(face.u("uAl"), 1f); glUniform1f(face.u("uBare"), 0f); glUniform1f(face.u("uSoft"), 0.045f); glUniform1f(face.u("uFace"), 99f)
                bind(face, if (eye) eyes[small] else mouths[small])
                range(d)
            }
            if (glass.any(::visible)) {
                begin(solid, a)
                glStencilFunc(GL_ALWAYS, 0, 255)
                glDisable(GL_CULL_FACE)
                for (d in glass) if (visible(d)) { material(solid, d, look, f); range(d) }
            }
            glStencilMask(255); glDepthMask(true)
            glBindVertexArray(0)
        }

        private var raised = 0f

        private fun begin(p: Program, a: Actor3D) {
            raised = a.rig.raise[0]
            glUseProgram(p.id)
            glUniform1i(p.u("uBones"), 1)
            glUniformMatrix4fv(p.u("uCam"), 1, false, a.camera, 0)
            glUniform3f(p.u("uEyeAt"), a.eye[0], a.eye[1], a.eye[2])
            glUniform4f(p.u("uPlace"), a.placing[0], a.placing[1], a.placing[2], a.placing[3])
            glUniform2f(p.u("uRaise"), a.rig.raise[0], a.rig.raise[1])
            glUniform1f(p.u("uBright"), if (bright) 1f else 0f)
            val b = model.box
            glUniform3f(p.u("uMin"), b[0], b[1], b[2]); glUniform3f(p.u("uSize"), b[3] - b[0], b[4] - b[1], b[5] - b[2])
        }

        private fun material(p: Program, d: Model3D.Draw, look: Outfit3D, f: Frame3D) {
            val n = name(d)
            val c = look.of(n); val s = Outfit3D.shade(hero, n)
            color(p.u("uC"), c)
            glUniform3f(p.u("uS"), (c shr 16 and 255) / 255f * s[0], (c shr 8 and 255) / 255f * s[1], (c and 255) / 255f * s[2])
            glUniform1f(p.u("uSoft"), if (n == "ten") 0.085f else if (n == "hair") 0.06f else 0.045f)
            glUniform1f(p.u("uBare"), if (n == "ten" && hero == Hero.TIZEMI && raised > 0.36f) 1f else 0f)
            if (p === outline) return
            glUniform1f(p.u("uWhite"), if (n == "beyaz" && bright) 1f else 0f)
            glUniform1f(p.u("uFace"), if (n == "ten" && f.small) faceLine else 99f)
            glUniform1f(p.u("uMetal"), if (n == "metal") 1f else 0f)
            glUniform1f(p.u("uTone"), if (n == "cam") 0.7f else if (n == "siyah" || n == "sort") 0.05f else 0f)
            glUniform1f(p.u("uGlow"), if (n == "cam") 0.35f else if (n == "isik") 0.9f else 0f)
            glUniform1f(p.u("uAl"), if (n == "cam") 0.42f else 1f)
            if (n == "hair") {
                color(p.u("uH0"), look.hair[0]); color(p.u("uH1"), look.hair[1]); color(p.u("uH2"), look.hair[2]); color(p.u("uHS"), look.hair[3])
                bind(p, hairMap)
            }
        }

        private fun range(d: Model3D.Draw) = glDrawElements(GL_TRIANGLES, d.count, GL_UNSIGNED_SHORT, d.first * 2)

        fun free() {
            glDeleteBuffers(2, buffers, 0); glDeleteVertexArrays(2, arrays, 0); glDeleteTextures(6, intArrayOf(eyes[0], eyes[1], mouths[0], mouths[1], hairMap, boneMap[0]), 0)
        }
    }

    private fun bind(p: Program, texture: Int) {
        glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, texture); glUniform1i(p.u("uMap"), 0)
    }

    private fun color(at: Int, c: Int) = glUniform3f(at, (c shr 16 and 255) / 255f, (c shr 8 and 255) / 255f, (c and 255) / 255f)

    private fun texture(assets: AssetManager, path: String): Int {
        val o = BitmapFactory.Options().apply { inPremultiplied = false; inScaled = false } // colours next to see-through pixels must survive
        val bmp = assets.open(path).use { BitmapFactory.decodeStream(it, null, o) } ?: throw IllegalStateException("cannot read $path")
        val id = IntArray(1)
        glGenTextures(1, id, 0)
        glBindTexture(GL_TEXTURE_2D, id[0])
        val px = ByteBuffer.allocateDirect(bmp.byteCount).order(ByteOrder.nativeOrder())
        bmp.copyPixelsToBuffer(px)
        px.position(0)
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, bmp.width, bmp.height, 0, GL_RGBA, GL_UNSIGNED_BYTE, px)
        glGenerateMipmap(GL_TEXTURE_2D)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE)
        bmp.recycle()
        check()
        return id[0]
    }

    private fun program(defines: String): Program {
        fun shader(kind: Int, code: String): Int {
            val s = glCreateShader(kind)
            glShaderSource(s, "#version 300 es\nprecision highp float; precision highp int;\n$defines$code")
            glCompileShader(s)
            val ok = IntArray(1)
            glGetShaderiv(s, GL_COMPILE_STATUS, ok, 0)
            if (ok[0] == 0) throw IllegalStateException("shader ($defines): " + glGetShaderInfoLog(s))
            return s
        }
        val v = shader(GL_VERTEX_SHADER, VERTEX); val f = shader(GL_FRAGMENT_SHADER, FRAGMENT)
        val id = glCreateProgram()
        glAttachShader(id, v); glAttachShader(id, f)
        glLinkProgram(id)
        val ok = IntArray(1)
        glGetProgramiv(id, GL_LINK_STATUS, ok, 0)
        if (ok[0] == 0) throw IllegalStateException("program ($defines): " + glGetProgramInfoLog(id))
        glDeleteShader(v); glDeleteShader(f)
        return Program(id)
    }

    private fun check() {
        val e = glGetError()
        if (e != GL_NO_ERROR) throw IllegalStateException("OpenGL error $e")
    }

    companion object {
        /** Lower edge of the teeth and top of the tongue in the mouth pictures. */
        internal fun mouthInside(hero: Hero, mouth: Moves3D.Mouth): IntArray? = if (hero == Hero.TIZEMI && mouth == Moves3D.Mouth.A) TIZEMI_A else MOUTH_INSIDE[mouth]
        private val TIZEMI_A = intArrayOf(174, 250)
        private val MOUTH_INSIDE = mapOf(
            Moves3D.Mouth.A to intArrayOf(180, 262), Moves3D.Mouth.I to intArrayOf(206, 0), Moves3D.Mouth.U to intArrayOf(0, 0),
            Moves3D.Mouth.E to intArrayOf(188, 250), Moves3D.Mouth.O to intArrayOf(0, 256), Moves3D.Mouth.GRIN to intArrayOf(198, 264)
        )

        private const val VERTEX = """
layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNormal; layout(location=2) in uvec4 aBone;
layout(location=3) in vec4 aWeight; layout(location=4) in vec2 aUv; layout(location=5) in vec2 aTone;
uniform highp sampler2D uBones;
uniform mat4 uCam; uniform vec3 uEyeAt, uMin, uSize; uniform vec4 uPlace; uniform vec2 uRaise; uniform float uOut, uNear, uSoft, uBright;
out vec3 vN; out vec3 vV; out vec2 vUv; out vec3 vP; out vec2 vTone; out vec3 vD;
vec4 row(int r){ return aWeight.x*texelFetch(uBones,ivec2(r,aBone.x),0)+aWeight.y*texelFetch(uBones,ivec2(r,aBone.y),0)
  +aWeight.z*texelFetch(uBones,ivec2(r,aBone.z),0)+aWeight.w*texelFetch(uBones,ivec2(r,aBone.w),0); }
void main(){
  vec3 p=uMin+aPos*uSize; vP=p;
  // aNormal.w marks shorts, thighs, stocking and strap; the stocking is pulled up to the shorts on a raised thigh
  float leg=step(.5,aNormal.w), raise=p.x>0.?uRaise.x:uRaise.y;
  if(uSoft<.05&&p.x>0.&&p.y<.69) p.y+=leg*.075*min(1.,raise*2.8)*smoothstep(.62,.655,p.y); vUv=aUv; vTone=aTone;
  vec4 r0=row(0), r1=row(1), r2=row(2), q=vec4(p,1.);
  vec3 w=vec3(dot(r0,q),dot(r1,q),dot(r2,q));
  vN=normalize(vec3(dot(r0.xyz,aNormal.xyz),dot(r1.xyz,aNormal.xyz),dot(r2.xyz,aNormal.xyz)));
  vec3 e=uEyeAt-w; vV=normalize(e);
  vD=vec3(e.x*r0.x+e.y*r1.x+e.z*r2.x, e.x*r0.y+e.y*r1.y+e.z*r2.y, e.x*r0.z+e.y*r1.z+e.z*r2.z);
  vec4 c=uCam*vec4(w,1.);
#ifdef OUTLINE
  vec2 n=normalize((uCam*vec4(vN,0.)).xy+1e-5);
  // the line gets thinner towards the tips of her hair
  c.xy+=n*(uSoft>.07?1.1:uSoft>.05&&uBright>.5?aTone.y:1.)*uOut*c.w;
  vec4 h=uCam*vec4(w-vV*.009,1.); c.z=h.z/h.w*c.w;
#endif
#ifdef FACE
  vec4 h=uCam*vec4(w+vV*uNear,1.); c.z=h.z/h.w*c.w;
#endif
  // under the skirt everything is drawn a little further back, the more the higher the thigh, so it never shows through
  if(leg>.5){ float up=1.-smoothstep(1.02,1.05,p.y);
    float g=up*((.045+.17*raise)*smoothstep(.48-.06*raise,.64-.08*raise,p.y)+(uSoft>.08?.012*smoothstep(.4,.5,p.y):0.));
    vec4 a=uCam*vec4(w,1.), k=uCam*vec4(w-vV*g,1.); c.z+=(k.z/k.w-a.z/a.w)*c.w; }
  gl_Position=vec4(uPlace.x*c.x+uPlace.y*c.y, uPlace.z*c.x+uPlace.w*c.y, c.z, c.w);
}"""

        private const val FRAGMENT = """
in vec3 vN; in vec3 vV; in vec2 vUv; in vec3 vP; in vec2 vTone; in vec3 vD; out vec4 o;
uniform vec3 uC,uS,uH0,uH1,uH2,uHS,uI0,uI1; uniform vec4 uMo; uniform vec2 uOff,uEye;
uniform float uSoft,uBare,uTone,uGlow,uAl,uMetal,uFace,uIr,uFlat,uBright,uWhite; uniform sampler2D uMap;
const vec3 L=vec3(.4506,.6209,.6409), LC=vec3(.62), AM=vec3(.42), RIM=vec3(.9,.8,.8);
#ifdef FACE
// inside the mouth: a ray goes in from the surface and meets the teeth, the tongue or the dark
vec3 inside(vec2 c,vec3 r,float depth){ vec2 p=vec2((c.x-.5)*.072,(1.-c.y)*.054); vec2 e=r.xy/max(-r.z,.25); vec3 k;
  vec2 b=p+e*.024; k=mix(mix(vec3(.42,.075,.13),vec3(.52,.09,.15),uBright),mix(vec3(.13,.022,.055),vec3(.26,.04,.08),uBright),smoothstep(.15,1.15,length((b-vec2(0.,.026))/vec2(.017,.015))));
  if(uMo.y>0.){ vec3 ce=vec3(0.,uMo.y-.0050,-.0125),ra=vec3(.0112,.0078,.0105),q0=(vec3(p,0.)-ce)/ra,qd=vec3(e,-1.)/ra; float A=dot(qd,qd),B=dot(q0,qd),C=dot(q0,q0)-1.,D=B*B-A*C;
    float t=(-B-sqrt(max(D,0.)))/A; vec3 n=q0+qd*t; vec3 tongue=mix(mix(vec3(.60,.20,.25),vec3(.80,.32,.36),uBright),mix(vec3(.95,.50,.49),vec3(1.,.56,.54),uBright),smoothstep(-.25,.75,n.y*.65+n.z*.55)); k=mix(k,tongue,smoothstep(0.,.12*A,D)); }
  if(uMo.x>0.){ vec2 h=p+e*.0030; h=p+e*(.0030+9.*h.x*h.x); float al=uMo.x+4.*h.x*h.x, fw=fwidth(h.y)+1e-5; float m=smoothstep(al-fw,al+fw,h.y); k*=1.-.45*smoothstep(al-.0045,al,h.y);
    k=mix(k,vec3(1.,.985,.965)*mix(1.,mix(.72,.86,uBright),smoothstep(.0060,.0135,abs(h.x))),m); }
  return k*mix(.74,1.,depth); }
#endif
void main(){
  if(uBare>.5&&vP.x>0.&&vP.x<.24&&vP.y>.3&&vP.y<.82) discard; // skin that the stocking covers
#ifdef OUTLINE
  o=vec4(uS*(AM+LC*.35)*(uSoft>.07?.10:uSoft>.05?.22:.30),1.); return;
#else
  vec3 N=normalize(vN),V=normalize(vV); if(!gl_FrontFacing)N=-N;
  float d=dot(N,L)*.5+.5-(1.-vTone.x)*2.; float a=1.; vec3 base=uC,sh=uS; float hi=0.;
#ifdef FACE
  vec2 du=vec2(0.); vec3 R=-normalize(vD);
  if(uFlat<.5&&uMo.w<.5){ vec2 g=vUv*vec2(4096.,3072.); g=vec2(abs(g.x-512.)-uEye.x,g.y-414.)/vec2(122.,uEye.y); if(vUv.y+uOff.y<.5)du=clamp(R.xy/max(-R.z,.3),-1.,1.)*vec2(1.,-1.)*.0020/vec2(.624,.468)*(1.-smoothstep(.74,1.20,length(g))); }
  vec4 t=texture(uMap,vUv+uOff+du); a=t.a; base=t.rgb;
  if(uMo.w>.5){ vec2 mu=vUv+uOff+vec2(0.,.5); float mk=texture(uMap,mu).a; if(mk>.003){ float in2=texture(uMap,mu-vec2(0.,.0075),2.).a*texture(uMap,mu-vec2(.003),2.).a; base=mix(base,inside(vUv*4.,R,smoothstep(.1,1.,in2)),mk); a=max(a,mk); } }
  if(a<.01)discard;
  if(uIr>.5){ float mx=max(base.r,max(base.g,base.b)),mn=min(base.r,min(base.g,base.b)),q=smoothstep(.10,.28,(mx-mn)/(mx+.001))*smoothstep(.05,.14,mx)*smoothstep(.85,.97,a)*step(vUv.y+uOff.y,.5); base=mix(base,mix(uI0,uI1,smoothstep(.05,.75,base.g))*(.55+.5*mx)*smoothstep(.02,.50,mx),q); }
  if(uFlat>.5){ o=vec4(base,a); return; }
  sh=base*vec3(.90,.78,.82);
#endif
#ifdef HAIR
  vec4 t=texture(uMap,vUv); base=t.r<.5?mix(uH0,uH1,t.r*2.):mix(uH1,uH2,t.r*2.-1.); base*=.66+.62*t.b; sh=base*vec3(.54,.47,.62);
  hi=t.g*smoothstep(.15,.75,1.-abs(dot(N,V)-.62)*1.6)*smoothstep(.30,.55,d);
#endif
  bool skin=uSoft>.07;
  if(vP.y>uFace&&vP.z>.022)d=max(d,uBright>.5?mix(.30,.95,smoothstep(.86,.94,vTone.x)):.95); // no shadow of the nose on a small face
  bool bright=uBright>.5,white=uWhite>.5;
  float w=(!bright?uSoft:skin?.07:white?.02:uSoft)+fwidth(d),es=skin?(bright?.56:.60):white?.66:.46; float k=smoothstep(es-w,es+w,d),k2=smoothstep(.24-w,.24+w,d);
  vec3 c=mix(mix(sh*.80,sh,k2),base,k)*(AM+LC*mix(bright?(skin?.90:white?.86:.62):(skin?.82:.55),1.,k));
  if(skin){ c*=mix(vec3(.985,.955,.95),vec3(1.),smoothstep(.55,.90,d)); c+=base*vec3(.02,-.004,-.004)*2.*k*(1.-k);
    float tn=clamp((.5-vTone.y)*2.,0.,1.); c*=mix(vec3(1.),vec3(.83,.655,.625),tn*mix(.55,1.,k)); c+=LC*vec3(.105,.095,.085)*max(vTone.y-.5,0.)*2.*k; }
#ifdef HAIR
  c=mix(c,uHS*(AM+LC),hi*.85);
#else
#ifndef FACE
  if(uMetal>.5){ float s=pow(max(dot(N,normalize(L+V)),0.),40.); c+=LC*smoothstep(.2,.5,s)*.6; c*=.75+.5*smoothstep(-.3,.6,N.y); }
  else { if(!skin&&!bright)c*=mix(vec3(.90,.885,.93),vec3(1.),smoothstep(.62-w,.62+w,d));
    if(!skin&&bright&&!white){ c*=mix(vec3(.92,.91,.95),vec3(1.),smoothstep(.62-w,.62+w,d)); // violet gleam on dark cloth
      c+=vec3(.050,.046,.072)*(1.-smoothstep(.20,.42,max(uC.r,max(uC.g,uC.b))))*smoothstep(.815,.855,d); }
     if(uTone>0.)c+=LC*smoothstep(.90,.97,max(dot(N,normalize(L+V)),0.))*uTone; }
#endif
#endif
#ifndef FACE
  float f=pow(1.-max(dot(N,V),0.),3.2)*smoothstep(-.35,.5,dot(N,normalize(vec3(-L.x,.35,-L.z*.6)))+.45);
#ifdef HAIR
  c+=RIM*smoothstep(.22,.55,f)*.07;
#else
  c+=RIM*smoothstep(.22,.55,f)*(skin?.14:.30);
#endif
#endif
  c+=base*uGlow; o=vec4(clamp(c,0.,1.),a*uAl);
#endif
}"""
    }
}
