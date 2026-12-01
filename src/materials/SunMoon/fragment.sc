$input v_texcoord0, v_data

#include <bgfx_shader.sh>

#ifndef INSTANCING
  #include <newb/config.h>
  #include <newb/functions/tonemap.h>

  uniform vec4 SunMoonColor;

  SAMPLER2D_AUTOREG(s_SunMoonTexture);
#endif

void main() {
  #ifndef INSTANCING
    bool isSun = v_data.x > 0.5;
    float t = v_data.y * 62.83185; // nhịp xoay theo chu kỳ ngày đêm

    if (isSun) {
      vec4 color = texture2D(s_SunMoonTexture, v_texcoord0);
      color.rgb *= SunMoonColor.rgb;
      color.rgb *= 4.4 * color.rgb;
      float tr = 1.0 - SunMoonColor.a;
      color.a *= 1.0 - tr * tr;
      color.rgb = colorCorrection(color.rgb);
      gl_FragColor = color;
    } else {
      // Đưa tọa độ UV về [-1, 1], tâm hố đen ở (0, 0)
      vec2 p = (v_texcoord0 - 0.5) * 2.0;
      float r = length(p);
      float ang = atan2(p.y, p.x);

      // Góc xoáy mạnh hơn khi càng gần lõi
      float swirl = ang + (1.1 / (r + 0.18)) - t * 2.5;

      // Các dải màu xoay quanh lõi (cam, vàng, tím/xanh nhạt)
      float band1 = 0.5 + 0.5 * sin(swirl * 3.0 + r * 10.0);
      float band2 = 0.5 + 0.5 * cos(swirl * 2.0 - r * 7.0 + t);

      vec3 colWarm = vec3(1.0, 0.42, 0.08);
      vec3 colGold = vec3(1.0, 0.82, 0.45);
      vec3 colCool = vec3(0.45, 0.55, 1.0);

      vec3 diskCol = mix(colWarm, colGold, band1);
      diskCol = mix(diskCol, colCool, band2 * 0.35);

      // Vành sáng quanh lõi đen + đĩa sáng mờ dần ra rìa
      float ring = exp(-pow((r - 0.24) / 0.055, 2.0)) * 2.2;
      float diskMask = smoothstep(0.95, 0.20, r) * (0.35 + 0.65 * band1);
      vec3 glow = diskCol * (diskMask * 1.1 + ring);

      // Lõi đen (chân trời sự kiện) ở tâm
      float coreMask = smoothstep(0.17, 0.22, r);
      vec3 finalRgb = glow * coreMask;

      // Làm mờ viền ngoài để không lộ khung vuông
      float outerFade = 1.0 - smoothstep(0.75, 1.0, r);
      float alpha = clamp((coreMask * 0.92 + ring * 0.7) * outerFade * SunMoonColor.a, 0.0, 1.0);

      finalRgb = colorCorrection(finalRgb);
      gl_FragColor = vec4(finalRgb, alpha);
    }
  #else
    gl_FragColor = vec4(0.0, 0.0, 0.0, 0.0);
  #endif
}
