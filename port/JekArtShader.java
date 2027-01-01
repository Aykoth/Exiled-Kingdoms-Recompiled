/**
 * Sprite shader for a 4K screen. The game draws its art with hard pixels, which a 4K screen would only double.
 * This blends neighbouring pixels instead. Colours are weighted by opacity, so transparent pixels add no dark rim,
 * and no pixel becomes more transparent than in the original, so map tiles keep meeting without gaps.
 */
final class JekArtShader {
    static boolean enabled;
    private static final String SAMPLE="texture2D(u_texture, v_texCoords)";
    private static final String CODE="""
        vec4 jekArt(sampler2D t,vec2 uv){
          ivec2 size=textureSize(t,0);
          vec2 p=uv*vec2(size);
          vec2 rate=fwidth(p);
          if(max(rate.x,rate.y)>0.99)return texture(t,uv);
          p-=0.5;
          ivec2 i=ivec2(floor(p)),last=size-1;
          vec2 f=p-floor(p);
          vec4 a=texelFetch(t,clamp(i,ivec2(0),last),0),b=texelFetch(t,clamp(i+ivec2(1,0),ivec2(0),last),0);
          vec4 c=texelFetch(t,clamp(i+ivec2(0,1),ivec2(0),last),0),d=texelFetch(t,clamp(i+ivec2(1,1),ivec2(0),last),0);
          vec4 w=vec4((1.0-f.x)*(1.0-f.y),f.x*(1.0-f.y),(1.0-f.x)*f.y,f.x*f.y);
          vec4 o=vec4(a.a,b.a,c.a,d.a),wo=w*o;
          float cover=wo.x+wo.y+wo.z+wo.w;
          if(cover<=0.0)return vec4(0.0);
          vec3 rgb=(a.rgb*wo.x+b.rgb*wo.y+c.rgb*wo.z+d.rgb*wo.w)/cover;
          float hard=f.y<0.5?(f.x<0.5?o.x:o.y):(f.x<0.5?o.z:o.w);
          float most=max(max(o.x,o.y),max(o.z,o.w)),least=min(min(o.x,o.y),min(o.z,o.w));
          cover=least<0.002&&most>0.998&&(hard<0.002||hard>0.998)&&all(lessThan(o*(1.0-o),vec4(0.002)))?hard:max(cover,hard);
          return vec4(rgb,cover);
        }
        """;
    static String rewrite(String source){
        int main=source.indexOf("void main");
        if(!enabled||main<0||!source.contains("v_color * "+SAMPLE))return source;
        return source.substring(0,main)+CODE+source.substring(main).replace(SAMPLE,"jekArt(u_texture, v_texCoords)");
    }
}
