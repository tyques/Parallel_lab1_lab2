public record ContrastConfig(
        boolean enableInversion,
        boolean enableContrast
) {
    public ContrastConfig() {
        this(true, true);
    }

    @Override
    public String toString() {
        return String.format(
                "Конфигурация: инверсия=%s, повышение контраста=%s",
                enableInversion ? "ВКЛ" : "ВЫКЛ",
                enableContrast ? "ВКЛ" : "ВЫКЛ"
        );
    }
}