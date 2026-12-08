package clean.app

/**
 * The colours of the eight themes (Round 42; the figures of `artifacts/round6/themes-proposal.md` for the twelve before), Dark then Light, as computed in `scratchpad/round2/round7/verify8.js`'s way
 * (WCAG 2.2 contrast): the colours, each look's own background and the contrast checks. The PR column is the colour of a PR mark standing on a page or card (the plaque's gold on Dark, its navy
 * on Light, Saffron Dark's lighter gold). Generated; edit nothing by hand.
 */
object Round6Spec {
    class Row(
        val dark: Boolean, val name: String, val page: Long, val card: Long, val text: Long, val muted: Long, val accent: Long, val ink: Long, val good: Long, val bad: Long, val pr: Long, val series: List<Long>, val bg: String,
        val textPage: Double, val textCard: Double, val mutedPage: Double, val mutedCard: Double, val accentPage: Double, val inkAccent: Double, val goodCard: Double, val badCard: Double, val prPage: Double, val prCard: Double, val seriesMin: Double,
    )

    val rows: List<Row> = listOf(
        Row(true, "Graphite", 0xFF0E0E0FL, 0xFF1B1B1CL, 0xFFF2F2F3L, 0xFFA3A3A7L, 0xFFF4F4F5L, 0xFF111113L, 0xFF2FD3A6L, 0xFFE5534BL, 0xFFFFC83DL, listOf(0xFFE1BE8EL, 0xFF8D8952L, 0xFF6788B3L, 0xFFBEBEF4L), "plain", 17.25, 15.38, 7.68, 6.85, 17.55, 17.16, 9.01, 4.65, 12.48, 11.13, 4.71),
        Row(true, "Sand", 0xFF100E0CL, 0xFF1D1A17L, 0xFFF3EFEAL, 0xFFACA399L, 0xFFD6C3A8L, 0xFF1A1510L, 0xFF2BC4DBL, 0xFFE55852L, 0xFFFFC83DL, listOf(0xFFE8B838L, 0xFF6B9BF0L, 0xFF9E7838L, 0xFF7AE0F5L), "hatch", 16.83, 15.13, 7.75, 6.97, 11.22, 10.56, 8.27, 4.82, 12.46, 11.2, 4.29),
        Row(true, "Crimson", 0xFF120B0BL, 0xFF1F1818L, 0xFFF4EFEEL, 0xFFADA1A1L, 0xFFEB4F55L, 0xFF1E0F10L, 0xFF2FD3A6L, 0xFFD454A6L, 0xFFFFC83DL, listOf(0xFFE2C162L, 0xFF16BBBCL, 0xFFB1E8FEL, 0xFF6A81CEL), "pools", 17.09, 15.33, 7.78, 6.98, 5.36, 5.11, 9.14, 4.67, 12.59, 11.3, 4.7),
        Row(true, "Saffron", 0xFF100D07L, 0xFF1D1A13L, 0xFFF2F0ECL, 0xFFA9A49BL, 0xFFFAC13BL, 0xFF191306L, 0xFF2FD3A6L, 0xFFE5534BL, 0xFFFFD147L, listOf(0xFFC3656FL, 0xFF8BF7CAL, 0xFF5188CDL, 0xFFBDBCFEL), "corner", 17.04, 15.26, 7.82, 7.0, 11.78, 11.22, 9.09, 4.69, 13.36, 11.96, 4.47),
        Row(true, "Chartreuse", 0xFF0C0F08L, 0xFF181C13L, 0xFFF0F2ECL, 0xFFA4AA9BL, 0xFFBBE336L, 0xFF141A06L, 0xFF1ED4C8L, 0xFFE5535BL, 0xFFFFC83DL, listOf(0xFF67A3FEL, 0xFFD98A42L, 0xFFC985D4L, 0xFF8CE6F5L), "stripes", 17.12, 15.33, 8.09, 7.25, 13.02, 11.99, 9.31, 4.71, 12.49, 11.18, 6.31),
        Row(true, "Teal", 0xFF070F0DL, 0xFF131C1AL, 0xFFECF1F0L, 0xFF9CA8A4L, 0xFF54D4B8L, 0xFF061713L, 0xFF0DCBEAL, 0xFFE5534BL, 0xFFFFC83DL, listOf(0xFFBF6583L, 0xFFD09945L, 0xFFEAE381L, 0xFF9D99EDL), "dots", 16.99, 15.23, 7.89, 7.07, 10.6, 10.08, 8.89, 4.69, 12.54, 11.24, 4.47),
        Row(true, "Cobalt", 0xFF0B0D13L, 0xFF181A20L, 0xFFEEF0F4L, 0xFFA0A5AEL, 0xFF6489FEL, 0xFF0E141FL, 0xFF2FD3A6L, 0xFFE5534BL, 0xFFFFC83DL, listOf(0xFFB0A946L, 0xFFBCF09FL, 0xFF60D4FEL, 0xFFB86797L), "grid", 17.02, 15.24, 7.85, 7.03, 6.06, 5.75, 9.1, 4.7, 12.56, 11.25, 4.49),
        Row(true, "Iris", 0xFF0E0C12L, 0xFF1B191FL, 0xFFF1EFF4L, 0xFFA6A3ACL, 0xFFBA8FF6L, 0xFF15111DL, 0xFF2FD3A6L, 0xFFE5534BL, 0xFFFFC83DL, listOf(0xFFBF6583L, 0xFFD09945L, 0xFFEAE381L, 0xFF96EFFEL), "rings", 17.03, 15.26, 7.83, 7.01, 7.73, 7.39, 9.12, 4.7, 12.58, 11.27, 4.48),
        Row(false, "Graphite", 0xFFF1F1F0L, 0xFFFFFFFFL, 0xFF121212L, 0xFF5F5F5BL, 0xFF1A1A1CL, 0xFFFFFFFFL, 0xFF047C5DL, 0xFFC0352DL, 0xFF151B36L, listOf(0xFF947446L, 0xFF534F18L, 0xFF304E75L, 0xFF7574A5L), "plain", 16.58, 18.73, 5.67, 6.41, 15.38, 17.38, 5.19, 5.54, 14.96, 16.91, 3.83),
        Row(false, "Sand", 0xFFF3EFEAL, 0xFFFFFFFFL, 0xFF1D1916L, 0xFF635B52L, 0xFF66513BL, 0xFFFFFFFFL, 0xFF04738AL, 0xFFC21E62L, 0xFF151B36L, listOf(0xFF9E720AL, 0xFF147D8DL, 0xFF2C4DA8L, 0xFF8A3B6EL), "hatch", 15.25, 17.46, 5.83, 6.67, 6.54, 7.49, 5.49, 5.74, 14.77, 16.91, 3.77),
        Row(false, "Crimson", 0xFFFAEDECL, 0xFFFFFFFFL, 0xFF201818L, 0xFF665756L, 0xFFB4232AL, 0xFFFFFFFFL, 0xFF047C5DL, 0xFF8A1E72L, 0xFF151B36L, listOf(0xFF258E6AL, 0xFF02707EL, 0xFF1D4D87L, 0xFF7470B9L), "pools", 15.26, 17.42, 6.0, 6.86, 5.72, 6.53, 5.19, 8.37, 14.81, 16.91, 3.57),
        Row(false, "Saffron", 0xFFF4F0E6L, 0xFFFFFFFFL, 0xFF1D1A14L, 0xFF605A4EL, 0xFF996304L, 0xFFFFFFFFL, 0xFF047C5DL, 0xFF9D050AL, 0xFF151B36L, listOf(0xFF7E3126L, 0xFF067272L, 0xFF6176BBL, 0xFF573C7FL), "corner", 15.25, 17.35, 6.01, 6.84, 4.46, 5.07, 5.19, 8.54, 14.86, 16.91, 3.83),
        Row(false, "Chartreuse", 0xFFEFF3E6L, 0xFFFFFFFFL, 0xFF191D12L, 0xFF59604CL, 0xFF587300L, 0xFFFFFFFFL, 0xFF027885L, 0xFFA81540L, 0xFF151B36L, listOf(0xFF2B4EA8L, 0xFF9E3B5CL, 0xFF04788AL, 0xFF5C4408L), "stripes", 15.2, 17.13, 5.82, 6.56, 4.82, 5.43, 5.21, 7.38, 15.0, 16.91, 4.59),
        Row(false, "Teal", 0xFFE7F3F0L, 0xFFFFFFFFL, 0xFF151C1AL, 0xFF4F5F5AL, 0xFF0D6D5EL, 0xFFFFFFFFL, 0xFF08768BL, 0xFFBC312AL, 0xFF151B36L, listOf(0xFF733E01L, 0xFF94771AL, 0xFF6176BBL, 0xFF573C7FL), "dots", 15.23, 17.31, 5.93, 6.74, 5.49, 6.24, 5.28, 5.82, 14.88, 16.91, 3.76),
        Row(false, "Cobalt", 0xFFECF0FAL, 0xFFFFFFFFL, 0xFF181B20L, 0xFF555B66L, 0xFF2A44BCL, 0xFFFFFFFFL, 0xFF047C5DL, 0xFFC0352DL, 0xFF151B36L, listOf(0xFF94771AL, 0xFF475403L, 0xFF028A9BL, 0xFF6D3369L), "grid", 15.13, 17.26, 5.99, 6.83, 6.94, 7.92, 5.19, 5.54, 14.82, 16.91, 3.6),
        Row(false, "Iris", 0xFFF1EEF8L, 0xFFFFFFFFL, 0xFF1B191FL, 0xFF5C5865L, 0xFF6D37AEL, 0xFFFFFFFFL, 0xFF047C5DL, 0xFFC0352DL, 0xFF151B36L, listOf(0xFF7C350EL, 0xFF94771AL, 0xFF025763L, 0xFF3082B5L), "rings", 15.2, 17.42, 6.03, 6.91, 6.53, 7.48, 5.19, 5.54, 14.76, 16.91, 3.68),
    )
}
