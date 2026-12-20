package dev.jackstar.foliage;

// Reach relative to a block, then preferred mask (0 round, 1 fine, 2 open) and effective snow layer bias.
record Species(float side, float up, float down, int mask, int snowBias) {
    static final Species OAK = new Species(.19f, .36f, .36f, 0, 0);

    static Species of(String path) {
        if (!Settings.INSTANCE.speciesVariation) return OAK;
        return switch (path) {
            case "block/spruce_leaves" -> new Species(.15f, .24f, .47f, 1, 2);
            case "block/birch_leaves" -> new Species(.16f, .33f, .29f, 1, -1);
            case "block/jungle_leaves" -> new Species(.24f, .39f, .44f, 0, -2);
            case "block/acacia_leaves" -> new Species(.26f, .17f, .20f, 2, -1);
            case "block/dark_oak_leaves" -> new Species(.17f, .27f, .27f, 0, 0);
            case "block/mangrove_leaves" -> new Species(.21f, .25f, .46f, 2, -2);
            case "block/cherry_leaves" -> new Species(.20f, .32f, .39f, 1, -1);
            case "block/pale_oak_leaves" -> new Species(.17f, .30f, .40f, 2, -2);
            case "block/azalea_leaves" -> new Species(.25f, .36f, .34f, 2, 0);
            case "block/flowering_azalea_leaves" -> new Species(.24f, .34f, .32f, 1, -1);
            case "block/red_poplar_leaves", "block/yellow_poplar_leaves", "block/orange_poplar_leaves" ->
                new Species(.14f, .46f, .25f, 1, 0);
            default -> OAK;
        };
    }
}
