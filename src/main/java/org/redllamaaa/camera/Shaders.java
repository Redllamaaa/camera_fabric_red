package org.redllamaaa.camera;

import net.minecraft.resources.Identifier;

import java.util.List;

public class Shaders {

    /** Filter names in cycle order; each one other than "none" is assets/camera/post_effect/<name>.json. */
    public static final List<String> SHADER_LIST = List.of("none", "black_and_white", "sepia", "desaturated",
            "overexposed", "oversaturated", "blurry", "inverted");

    public static Identifier getShader(String name) {
        return name == null || name.equals("none") || !SHADER_LIST.contains(name) ? null : CameraMod.id(name);
    }
}
