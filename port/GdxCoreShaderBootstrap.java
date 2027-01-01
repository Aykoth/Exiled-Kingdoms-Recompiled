/* SPDX-License-Identifier: Apache-2.0 */
import com.badlogic.gdx.graphics.glutils.ShaderProgram;

/** Install before the original game creates its first SpriteBatch. */
public final class GdxCoreShaderBootstrap {
    private GdxCoreShaderBootstrap() {}

    public static void install() {
        ShaderProgram.prependVertexCode =
            "#version 330 core\n" +
            "#define attribute in\n" +
            "#define varying out\n";
        ShaderProgram.prependFragmentCode =
            "#version 330 core\n" +
            "#define varying in\n" +
            "out vec4 fragColor;\n" +
            "#define gl_FragColor fragColor\n" +
            "#define texture2D texture\n";
    }
}
