package click.erikaalk.coloroskit.bridge

/** 分亮暗的原始值（材质桥用，不依赖 Compose）。 */
class BThemed<T>(val light: T, val dark: T) {
    fun of(dark: Boolean): T = if (dark) this.dark else light
}
