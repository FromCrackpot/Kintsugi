    context(step: Step)
    override fun update() {
        val pointer = step.input.pointer?.position ?: return
        // A point joined with itself makes no line, and meet would throw
        if (pointer == ANCHOR) return
        line = LineNode(ANCHOR join pointer, GREEN_LINE)
        meet = DipoleNode(line meet circle, GOLD_DIPOLE)
    }
