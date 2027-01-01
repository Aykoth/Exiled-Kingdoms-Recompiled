// Generated from the libGDX GL20/GL30 interfaces: direct natives for frequent calls, checked dispatch for the rest.
final class JekGl implements com.badlogic.gdx.graphics.GL30 {
    private final GdxGlDispatch d;
    JekGl(GdxGlDispatch d){this.d=d;}
    public void glActiveTexture(int a0){GdxGlDispatch.nglActiveTexture(a0);}
    public void glBindTexture(int a0,int a1){GdxGlDispatch.nglBindTexture(a0,a1);}
    public void glBlendFunc(int a0,int a1){GdxGlDispatch.nglBlendFunc(a0,a1);}
    public void glClear(int a0){GdxGlDispatch.nglClear(a0);}
    public void glClearColor(float a0,float a1,float a2,float a3){d.invoke("glClearColor",a0,a1,a2,a3);}
    public void glClearDepthf(float a0){d.invoke("glClearDepthf",a0);}
    public void glClearStencil(int a0){d.invoke("glClearStencil",a0);}
    public void glColorMask(boolean a0,boolean a1,boolean a2,boolean a3){d.invoke("glColorMask",a0,a1,a2,a3);}
    public void glCompressedTexImage2D(int a0,int a1,int a2,int a3,int a4,int a5,int a6,java.nio.Buffer a7){d.invoke("glCompressedTexImage2D",a0,a1,a2,a3,a4,a5,a6,a7);}
    public void glCompressedTexSubImage2D(int a0,int a1,int a2,int a3,int a4,int a5,int a6,int a7,java.nio.Buffer a8){d.invoke("glCompressedTexSubImage2D",a0,a1,a2,a3,a4,a5,a6,a7,a8);}
    public void glCopyTexImage2D(int a0,int a1,int a2,int a3,int a4,int a5,int a6,int a7){d.invoke("glCopyTexImage2D",a0,a1,a2,a3,a4,a5,a6,a7);}
    public void glCopyTexSubImage2D(int a0,int a1,int a2,int a3,int a4,int a5,int a6,int a7){d.invoke("glCopyTexSubImage2D",a0,a1,a2,a3,a4,a5,a6,a7);}
    public void glCullFace(int a0){d.invoke("glCullFace",a0);}
    public void glDeleteTextures(int a0,java.nio.IntBuffer a1){d.invoke("glDeleteTextures",a0,a1);}
    public void glDeleteTexture(int a0){d.invoke("glDeleteTexture",a0);}
    public void glDepthFunc(int a0){d.invoke("glDepthFunc",a0);}
    public void glDepthMask(boolean a0){GdxGlDispatch.nglDepthMask(a0);}
    public void glDepthRangef(float a0,float a1){d.invoke("glDepthRangef",a0,a1);}
    public void glDisable(int a0){if(a0!=GL_TEXTURE_2D)GdxGlDispatch.nglDisable(a0);}
    public void glDrawArrays(int a0,int a1,int a2){GdxGlDispatch.nglDrawArrays(a0,a1,a2);}
    public void glDrawElements(int a0,int a1,int a2,java.nio.Buffer a3){d.invoke("glDrawElements",a0,a1,a2,a3);}
    public void glEnable(int a0){if(a0!=GL_TEXTURE_2D)GdxGlDispatch.nglEnable(a0);}
    public void glFinish(){d.invoke("glFinish");}
    public void glFlush(){d.invoke("glFlush");}
    public void glFrontFace(int a0){d.invoke("glFrontFace",a0);}
    public void glGenTextures(int a0,java.nio.IntBuffer a1){d.invoke("glGenTextures",a0,a1);}
    public int glGenTexture(){return (Integer)d.invoke("glGenTexture");}
    public int glGetError(){return (Integer)d.invoke("glGetError");}
    public void glGetIntegerv(int a0,java.nio.IntBuffer a1){d.invoke("glGetIntegerv",a0,a1);}
    public java.lang.String glGetString(int a0){return (java.lang.String)d.invoke("glGetString",a0);}
    public void glHint(int a0,int a1){d.invoke("glHint",a0,a1);}
    public void glLineWidth(float a0){d.invoke("glLineWidth",a0);}
    public void glPixelStorei(int a0,int a1){d.invoke("glPixelStorei",a0,a1);}
    public void glPolygonOffset(float a0,float a1){d.invoke("glPolygonOffset",a0,a1);}
    public void glReadPixels(int a0,int a1,int a2,int a3,int a4,int a5,java.nio.Buffer a6){d.invoke("glReadPixels",a0,a1,a2,a3,a4,a5,a6);}
    public void glScissor(int a0,int a1,int a2,int a3){GdxGlDispatch.nglScissor(a0,a1,a2,a3);}
    public void glStencilFunc(int a0,int a1,int a2){d.invoke("glStencilFunc",a0,a1,a2);}
    public void glStencilMask(int a0){d.invoke("glStencilMask",a0);}
    public void glStencilOp(int a0,int a1,int a2){d.invoke("glStencilOp",a0,a1,a2);}
    public void glTexImage2D(int a0,int a1,int a2,int a3,int a4,int a5,int a6,int a7,java.nio.Buffer a8){d.invoke("glTexImage2D",a0,a1,a2,a3,a4,a5,a6,a7,a8);}
    public void glTexParameterf(int a0,int a1,float a2){d.invoke("glTexParameterf",a0,a1,a2);}
    public void glTexSubImage2D(int a0,int a1,int a2,int a3,int a4,int a5,int a6,int a7,java.nio.Buffer a8){d.invoke("glTexSubImage2D",a0,a1,a2,a3,a4,a5,a6,a7,a8);}
    public void glViewport(int a0,int a1,int a2,int a3){GdxGlDispatch.nglViewport(a0,a1,a2,a3);}
    public void glAttachShader(int a0,int a1){d.invoke("glAttachShader",a0,a1);}
    public void glBindAttribLocation(int a0,int a1,java.lang.String a2){d.invoke("glBindAttribLocation",a0,a1,a2);}
    public void glBindBuffer(int a0,int a1){GdxGlDispatch.nglBindBuffer(a0,a1);}
    public void glBindFramebuffer(int a0,int a1){d.invoke("glBindFramebuffer",a0,a1);}
    public void glBindRenderbuffer(int a0,int a1){d.invoke("glBindRenderbuffer",a0,a1);}
    public void glBlendColor(float a0,float a1,float a2,float a3){d.invoke("glBlendColor",a0,a1,a2,a3);}
    public void glBlendEquation(int a0){d.invoke("glBlendEquation",a0);}
    public void glBlendEquationSeparate(int a0,int a1){d.invoke("glBlendEquationSeparate",a0,a1);}
    public void glBlendFuncSeparate(int a0,int a1,int a2,int a3){GdxGlDispatch.nglBlendFuncSeparate(a0,a1,a2,a3);}
    public void glBufferData(int a0,int a1,java.nio.Buffer a2,int a3){d.bufferData(a0,a1,a2,a3);}
    public void glBufferSubData(int a0,int a1,int a2,java.nio.Buffer a3){d.bufferSubData(a0,a1,a2,a3);}
    public int glCheckFramebufferStatus(int a0){return (Integer)d.invoke("glCheckFramebufferStatus",a0);}
    public void glCompileShader(int a0){d.invoke("glCompileShader",a0);}
    public int glCreateProgram(){return (Integer)d.invoke("glCreateProgram");}
    public int glCreateShader(int a0){return (Integer)d.invoke("glCreateShader",a0);}
    public void glDeleteBuffer(int a0){d.invoke("glDeleteBuffer",a0);}
    public void glDeleteBuffers(int a0,java.nio.IntBuffer a1){d.invoke("glDeleteBuffers",a0,a1);}
    public void glDeleteFramebuffer(int a0){d.invoke("glDeleteFramebuffer",a0);}
    public void glDeleteFramebuffers(int a0,java.nio.IntBuffer a1){d.invoke("glDeleteFramebuffers",a0,a1);}
    public void glDeleteProgram(int a0){d.invoke("glDeleteProgram",a0);}
    public void glDeleteRenderbuffer(int a0){d.invoke("glDeleteRenderbuffer",a0);}
    public void glDeleteRenderbuffers(int a0,java.nio.IntBuffer a1){d.invoke("glDeleteRenderbuffers",a0,a1);}
    public void glDeleteShader(int a0){d.invoke("glDeleteShader",a0);}
    public void glDetachShader(int a0,int a1){d.invoke("glDetachShader",a0,a1);}
    public void glDisableVertexAttribArray(int a0){GdxGlDispatch.nglDisableVertexAttribArray(a0);}
    public void glDrawElements(int a0,int a1,int a2,int a3){GdxGlDispatch.nDrawElements(a0,a1,a2,a3);}
    public void glEnableVertexAttribArray(int a0){GdxGlDispatch.nglEnableVertexAttribArray(a0);}
    public void glFramebufferRenderbuffer(int a0,int a1,int a2,int a3){d.invoke("glFramebufferRenderbuffer",a0,a1,a2,a3);}
    public void glFramebufferTexture2D(int a0,int a1,int a2,int a3,int a4){d.invoke("glFramebufferTexture2D",a0,a1,a2,a3,a4);}
    public int glGenBuffer(){return (Integer)d.invoke("glGenBuffer");}
    public void glGenBuffers(int a0,java.nio.IntBuffer a1){d.invoke("glGenBuffers",a0,a1);}
    public void glGenerateMipmap(int a0){d.invoke("glGenerateMipmap",a0);}
    public int glGenFramebuffer(){return (Integer)d.invoke("glGenFramebuffer");}
    public void glGenFramebuffers(int a0,java.nio.IntBuffer a1){d.invoke("glGenFramebuffers",a0,a1);}
    public int glGenRenderbuffer(){return (Integer)d.invoke("glGenRenderbuffer");}
    public void glGenRenderbuffers(int a0,java.nio.IntBuffer a1){d.invoke("glGenRenderbuffers",a0,a1);}
    public java.lang.String glGetActiveAttrib(int a0,int a1,java.nio.IntBuffer a2,java.nio.IntBuffer a3){return (java.lang.String)d.invoke("glGetActiveAttrib",a0,a1,a2,a3);}
    public java.lang.String glGetActiveUniform(int a0,int a1,java.nio.IntBuffer a2,java.nio.IntBuffer a3){return (java.lang.String)d.invoke("glGetActiveUniform",a0,a1,a2,a3);}
    public void glGetAttachedShaders(int a0,int a1,java.nio.Buffer a2,java.nio.IntBuffer a3){d.invoke("glGetAttachedShaders",a0,a1,a2,a3);}
    public int glGetAttribLocation(int a0,java.lang.String a1){return (Integer)d.invoke("glGetAttribLocation",a0,a1);}
    public void glGetBooleanv(int a0,java.nio.Buffer a1){d.invoke("glGetBooleanv",a0,a1);}
    public void glGetBufferParameteriv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glGetBufferParameteriv",a0,a1,a2);}
    public void glGetFloatv(int a0,java.nio.FloatBuffer a1){d.invoke("glGetFloatv",a0,a1);}
    public void glGetFramebufferAttachmentParameteriv(int a0,int a1,int a2,java.nio.IntBuffer a3){d.invoke("glGetFramebufferAttachmentParameteriv",a0,a1,a2,a3);}
    public void glGetProgramiv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glGetProgramiv",a0,a1,a2);}
    public java.lang.String glGetProgramInfoLog(int a0){return (java.lang.String)d.invoke("glGetProgramInfoLog",a0);}
    public void glGetRenderbufferParameteriv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glGetRenderbufferParameteriv",a0,a1,a2);}
    public void glGetShaderiv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glGetShaderiv",a0,a1,a2);}
    public java.lang.String glGetShaderInfoLog(int a0){return (java.lang.String)d.invoke("glGetShaderInfoLog",a0);}
    public void glGetShaderPrecisionFormat(int a0,int a1,java.nio.IntBuffer a2,java.nio.IntBuffer a3){d.invoke("glGetShaderPrecisionFormat",a0,a1,a2,a3);}
    public void glGetTexParameterfv(int a0,int a1,java.nio.FloatBuffer a2){d.invoke("glGetTexParameterfv",a0,a1,a2);}
    public void glGetTexParameteriv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glGetTexParameteriv",a0,a1,a2);}
    public void glGetUniformfv(int a0,int a1,java.nio.FloatBuffer a2){d.invoke("glGetUniformfv",a0,a1,a2);}
    public void glGetUniformiv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glGetUniformiv",a0,a1,a2);}
    public int glGetUniformLocation(int a0,java.lang.String a1){return (Integer)d.invoke("glGetUniformLocation",a0,a1);}
    public void glGetVertexAttribfv(int a0,int a1,java.nio.FloatBuffer a2){d.invoke("glGetVertexAttribfv",a0,a1,a2);}
    public void glGetVertexAttribiv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glGetVertexAttribiv",a0,a1,a2);}
    public void glGetVertexAttribPointerv(int a0,int a1,java.nio.Buffer a2){d.invoke("glGetVertexAttribPointerv",a0,a1,a2);}
    public boolean glIsBuffer(int a0){return (Boolean)d.invoke("glIsBuffer",a0);}
    public boolean glIsEnabled(int a0){return (Boolean)d.invoke("glIsEnabled",a0);}
    public boolean glIsFramebuffer(int a0){return (Boolean)d.invoke("glIsFramebuffer",a0);}
    public boolean glIsProgram(int a0){return (Boolean)d.invoke("glIsProgram",a0);}
    public boolean glIsRenderbuffer(int a0){return (Boolean)d.invoke("glIsRenderbuffer",a0);}
    public boolean glIsShader(int a0){return (Boolean)d.invoke("glIsShader",a0);}
    public boolean glIsTexture(int a0){return (Boolean)d.invoke("glIsTexture",a0);}
    public void glLinkProgram(int a0){d.invoke("glLinkProgram",a0);}
    public void glReleaseShaderCompiler(){d.invoke("glReleaseShaderCompiler");}
    public void glRenderbufferStorage(int a0,int a1,int a2,int a3){d.invoke("glRenderbufferStorage",a0,a1,a2,a3);}
    public void glSampleCoverage(float a0,boolean a1){d.invoke("glSampleCoverage",a0,a1);}
    public void glShaderBinary(int a0,java.nio.IntBuffer a1,int a2,java.nio.Buffer a3,int a4){d.invoke("glShaderBinary",a0,a1,a2,a3,a4);}
    public void glShaderSource(int a0,java.lang.String a1){d.invoke("glShaderSource",a0,a1);}
    public void glStencilFuncSeparate(int a0,int a1,int a2,int a3){d.invoke("glStencilFuncSeparate",a0,a1,a2,a3);}
    public void glStencilMaskSeparate(int a0,int a1){d.invoke("glStencilMaskSeparate",a0,a1);}
    public void glStencilOpSeparate(int a0,int a1,int a2,int a3){d.invoke("glStencilOpSeparate",a0,a1,a2,a3);}
    public void glTexParameterfv(int a0,int a1,java.nio.FloatBuffer a2){d.invoke("glTexParameterfv",a0,a1,a2);}
    public void glTexParameteri(int a0,int a1,int a2){d.invoke("glTexParameteri",a0,a1,a2);}
    public void glTexParameteriv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glTexParameteriv",a0,a1,a2);}
    public void glUniform1f(int a0,float a1){GdxGlDispatch.nglUniform1f(a0,a1);}
    public void glUniform1fv(int a0,int a1,java.nio.FloatBuffer a2){d.invoke("glUniform1fv",a0,a1,a2);}
    public void glUniform1fv(int a0,int a1,float[] a2,int a3){d.invoke("glUniform1fv",a0,a1,a2,a3);}
    public void glUniform1i(int a0,int a1){GdxGlDispatch.nglUniform1i(a0,a1);}
    public void glUniform1iv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glUniform1iv",a0,a1,a2);}
    public void glUniform1iv(int a0,int a1,int[] a2,int a3){d.invoke("glUniform1iv",a0,a1,a2,a3);}
    public void glUniform2f(int a0,float a1,float a2){d.invoke("glUniform2f",a0,a1,a2);}
    public void glUniform2fv(int a0,int a1,java.nio.FloatBuffer a2){d.invoke("glUniform2fv",a0,a1,a2);}
    public void glUniform2fv(int a0,int a1,float[] a2,int a3){d.invoke("glUniform2fv",a0,a1,a2,a3);}
    public void glUniform2i(int a0,int a1,int a2){d.invoke("glUniform2i",a0,a1,a2);}
    public void glUniform2iv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glUniform2iv",a0,a1,a2);}
    public void glUniform2iv(int a0,int a1,int[] a2,int a3){d.invoke("glUniform2iv",a0,a1,a2,a3);}
    public void glUniform3f(int a0,float a1,float a2,float a3){d.invoke("glUniform3f",a0,a1,a2,a3);}
    public void glUniform3fv(int a0,int a1,java.nio.FloatBuffer a2){d.invoke("glUniform3fv",a0,a1,a2);}
    public void glUniform3fv(int a0,int a1,float[] a2,int a3){d.invoke("glUniform3fv",a0,a1,a2,a3);}
    public void glUniform3i(int a0,int a1,int a2,int a3){d.invoke("glUniform3i",a0,a1,a2,a3);}
    public void glUniform3iv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glUniform3iv",a0,a1,a2);}
    public void glUniform3iv(int a0,int a1,int[] a2,int a3){d.invoke("glUniform3iv",a0,a1,a2,a3);}
    public void glUniform4f(int a0,float a1,float a2,float a3,float a4){d.invoke("glUniform4f",a0,a1,a2,a3,a4);}
    public void glUniform4fv(int a0,int a1,java.nio.FloatBuffer a2){d.invoke("glUniform4fv",a0,a1,a2);}
    public void glUniform4fv(int a0,int a1,float[] a2,int a3){d.invoke("glUniform4fv",a0,a1,a2,a3);}
    public void glUniform4i(int a0,int a1,int a2,int a3,int a4){d.invoke("glUniform4i",a0,a1,a2,a3,a4);}
    public void glUniform4iv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glUniform4iv",a0,a1,a2);}
    public void glUniform4iv(int a0,int a1,int[] a2,int a3){d.invoke("glUniform4iv",a0,a1,a2,a3);}
    public void glUniformMatrix2fv(int a0,int a1,boolean a2,java.nio.FloatBuffer a3){d.invoke("glUniformMatrix2fv",a0,a1,a2,a3);}
    public void glUniformMatrix2fv(int a0,int a1,boolean a2,float[] a3,int a4){d.invoke("glUniformMatrix2fv",a0,a1,a2,a3,a4);}
    public void glUniformMatrix3fv(int a0,int a1,boolean a2,java.nio.FloatBuffer a3){d.invoke("glUniformMatrix3fv",a0,a1,a2,a3);}
    public void glUniformMatrix3fv(int a0,int a1,boolean a2,float[] a3,int a4){d.invoke("glUniformMatrix3fv",a0,a1,a2,a3,a4);}
    public void glUniformMatrix4fv(int a0,int a1,boolean a2,java.nio.FloatBuffer a3){d.invoke("glUniformMatrix4fv",a0,a1,a2,a3);}
    public void glUniformMatrix4fv(int a0,int a1,boolean a2,float[] a3,int a4){d.matrix4(a0,a1,a2,a3,a4);}
    public void glUseProgram(int a0){GdxGlDispatch.nglUseProgram(a0);}
    public void glValidateProgram(int a0){d.invoke("glValidateProgram",a0);}
    public void glVertexAttrib1f(int a0,float a1){d.invoke("glVertexAttrib1f",a0,a1);}
    public void glVertexAttrib1fv(int a0,java.nio.FloatBuffer a1){d.invoke("glVertexAttrib1fv",a0,a1);}
    public void glVertexAttrib2f(int a0,float a1,float a2){d.invoke("glVertexAttrib2f",a0,a1,a2);}
    public void glVertexAttrib2fv(int a0,java.nio.FloatBuffer a1){d.invoke("glVertexAttrib2fv",a0,a1);}
    public void glVertexAttrib3f(int a0,float a1,float a2,float a3){d.invoke("glVertexAttrib3f",a0,a1,a2,a3);}
    public void glVertexAttrib3fv(int a0,java.nio.FloatBuffer a1){d.invoke("glVertexAttrib3fv",a0,a1);}
    public void glVertexAttrib4f(int a0,float a1,float a2,float a3,float a4){d.invoke("glVertexAttrib4f",a0,a1,a2,a3,a4);}
    public void glVertexAttrib4fv(int a0,java.nio.FloatBuffer a1){d.invoke("glVertexAttrib4fv",a0,a1);}
    public void glVertexAttribPointer(int a0,int a1,int a2,boolean a3,int a4,java.nio.Buffer a5){d.invoke("glVertexAttribPointer",a0,a1,a2,a3,a4,a5);}
    public void glVertexAttribPointer(int a0,int a1,int a2,boolean a3,int a4,int a5){GdxGlDispatch.nVertexPointer(a0,a1,a2,a3,a4,a5);}
    public void glReadBuffer(int a0){d.invoke("glReadBuffer",a0);}
    public void glDrawRangeElements(int a0,int a1,int a2,int a3,int a4,java.nio.Buffer a5){d.invoke("glDrawRangeElements",a0,a1,a2,a3,a4,a5);}
    public void glDrawRangeElements(int a0,int a1,int a2,int a3,int a4,int a5){d.invoke("glDrawRangeElements",a0,a1,a2,a3,a4,a5);}
    public void glTexImage3D(int a0,int a1,int a2,int a3,int a4,int a5,int a6,int a7,int a8,java.nio.Buffer a9){d.invoke("glTexImage3D",a0,a1,a2,a3,a4,a5,a6,a7,a8,a9);}
    public void glTexImage3D(int a0,int a1,int a2,int a3,int a4,int a5,int a6,int a7,int a8,int a9){d.invoke("glTexImage3D",a0,a1,a2,a3,a4,a5,a6,a7,a8,a9);}
    public void glTexSubImage3D(int a0,int a1,int a2,int a3,int a4,int a5,int a6,int a7,int a8,int a9,java.nio.Buffer a10){d.invoke("glTexSubImage3D",a0,a1,a2,a3,a4,a5,a6,a7,a8,a9,a10);}
    public void glTexSubImage3D(int a0,int a1,int a2,int a3,int a4,int a5,int a6,int a7,int a8,int a9,int a10){d.invoke("glTexSubImage3D",a0,a1,a2,a3,a4,a5,a6,a7,a8,a9,a10);}
    public void glCopyTexSubImage3D(int a0,int a1,int a2,int a3,int a4,int a5,int a6,int a7,int a8){d.invoke("glCopyTexSubImage3D",a0,a1,a2,a3,a4,a5,a6,a7,a8);}
    public void glGenQueries(int a0,int[] a1,int a2){d.invoke("glGenQueries",a0,a1,a2);}
    public void glGenQueries(int a0,java.nio.IntBuffer a1){d.invoke("glGenQueries",a0,a1);}
    public void glDeleteQueries(int a0,int[] a1,int a2){d.invoke("glDeleteQueries",a0,a1,a2);}
    public void glDeleteQueries(int a0,java.nio.IntBuffer a1){d.invoke("glDeleteQueries",a0,a1);}
    public boolean glIsQuery(int a0){return (Boolean)d.invoke("glIsQuery",a0);}
    public void glBeginQuery(int a0,int a1){d.invoke("glBeginQuery",a0,a1);}
    public void glEndQuery(int a0){d.invoke("glEndQuery",a0);}
    public void glGetQueryiv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glGetQueryiv",a0,a1,a2);}
    public void glGetQueryObjectuiv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glGetQueryObjectuiv",a0,a1,a2);}
    public boolean glUnmapBuffer(int a0){return (Boolean)d.invoke("glUnmapBuffer",a0);}
    public java.nio.Buffer glGetBufferPointerv(int a0,int a1){return (java.nio.Buffer)d.invoke("glGetBufferPointerv",a0,a1);}
    public void glDrawBuffers(int a0,java.nio.IntBuffer a1){d.invoke("glDrawBuffers",a0,a1);}
    public void glUniformMatrix2x3fv(int a0,int a1,boolean a2,java.nio.FloatBuffer a3){d.invoke("glUniformMatrix2x3fv",a0,a1,a2,a3);}
    public void glUniformMatrix3x2fv(int a0,int a1,boolean a2,java.nio.FloatBuffer a3){d.invoke("glUniformMatrix3x2fv",a0,a1,a2,a3);}
    public void glUniformMatrix2x4fv(int a0,int a1,boolean a2,java.nio.FloatBuffer a3){d.invoke("glUniformMatrix2x4fv",a0,a1,a2,a3);}
    public void glUniformMatrix4x2fv(int a0,int a1,boolean a2,java.nio.FloatBuffer a3){d.invoke("glUniformMatrix4x2fv",a0,a1,a2,a3);}
    public void glUniformMatrix3x4fv(int a0,int a1,boolean a2,java.nio.FloatBuffer a3){d.invoke("glUniformMatrix3x4fv",a0,a1,a2,a3);}
    public void glUniformMatrix4x3fv(int a0,int a1,boolean a2,java.nio.FloatBuffer a3){d.invoke("glUniformMatrix4x3fv",a0,a1,a2,a3);}
    public void glBlitFramebuffer(int a0,int a1,int a2,int a3,int a4,int a5,int a6,int a7,int a8,int a9){d.invoke("glBlitFramebuffer",a0,a1,a2,a3,a4,a5,a6,a7,a8,a9);}
    public void glRenderbufferStorageMultisample(int a0,int a1,int a2,int a3,int a4){d.invoke("glRenderbufferStorageMultisample",a0,a1,a2,a3,a4);}
    public void glFramebufferTextureLayer(int a0,int a1,int a2,int a3,int a4){d.invoke("glFramebufferTextureLayer",a0,a1,a2,a3,a4);}
    public void glFlushMappedBufferRange(int a0,int a1,int a2){d.invoke("glFlushMappedBufferRange",a0,a1,a2);}
    public void glBindVertexArray(int a0){d.bindVao(a0);}
    public void glDeleteVertexArrays(int a0,int[] a1,int a2){d.invoke("glDeleteVertexArrays",a0,a1,a2);}
    public void glDeleteVertexArrays(int a0,java.nio.IntBuffer a1){d.invoke("glDeleteVertexArrays",a0,a1);}
    public void glGenVertexArrays(int a0,int[] a1,int a2){d.invoke("glGenVertexArrays",a0,a1,a2);}
    public void glGenVertexArrays(int a0,java.nio.IntBuffer a1){d.invoke("glGenVertexArrays",a0,a1);}
    public boolean glIsVertexArray(int a0){return (Boolean)d.invoke("glIsVertexArray",a0);}
    public void glBeginTransformFeedback(int a0){d.invoke("glBeginTransformFeedback",a0);}
    public void glEndTransformFeedback(){d.invoke("glEndTransformFeedback");}
    public void glBindBufferRange(int a0,int a1,int a2,int a3,int a4){d.invoke("glBindBufferRange",a0,a1,a2,a3,a4);}
    public void glBindBufferBase(int a0,int a1,int a2){d.invoke("glBindBufferBase",a0,a1,a2);}
    public void glTransformFeedbackVaryings(int a0,java.lang.String[] a1,int a2){d.invoke("glTransformFeedbackVaryings",a0,a1,a2);}
    public void glVertexAttribIPointer(int a0,int a1,int a2,int a3,int a4){d.invoke("glVertexAttribIPointer",a0,a1,a2,a3,a4);}
    public void glGetVertexAttribIiv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glGetVertexAttribIiv",a0,a1,a2);}
    public void glGetVertexAttribIuiv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glGetVertexAttribIuiv",a0,a1,a2);}
    public void glVertexAttribI4i(int a0,int a1,int a2,int a3,int a4){d.invoke("glVertexAttribI4i",a0,a1,a2,a3,a4);}
    public void glVertexAttribI4ui(int a0,int a1,int a2,int a3,int a4){d.invoke("glVertexAttribI4ui",a0,a1,a2,a3,a4);}
    public void glGetUniformuiv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glGetUniformuiv",a0,a1,a2);}
    public int glGetFragDataLocation(int a0,java.lang.String a1){return (Integer)d.invoke("glGetFragDataLocation",a0,a1);}
    public void glUniform1uiv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glUniform1uiv",a0,a1,a2);}
    public void glUniform3uiv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glUniform3uiv",a0,a1,a2);}
    public void glUniform4uiv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glUniform4uiv",a0,a1,a2);}
    public void glClearBufferiv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glClearBufferiv",a0,a1,a2);}
    public void glClearBufferuiv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glClearBufferuiv",a0,a1,a2);}
    public void glClearBufferfv(int a0,int a1,java.nio.FloatBuffer a2){d.invoke("glClearBufferfv",a0,a1,a2);}
    public void glClearBufferfi(int a0,int a1,float a2,int a3){d.invoke("glClearBufferfi",a0,a1,a2,a3);}
    public java.lang.String glGetStringi(int a0,int a1){return (java.lang.String)d.invoke("glGetStringi",a0,a1);}
    public void glCopyBufferSubData(int a0,int a1,int a2,int a3,int a4){d.invoke("glCopyBufferSubData",a0,a1,a2,a3,a4);}
    public void glGetUniformIndices(int a0,java.lang.String[] a1,java.nio.IntBuffer a2){d.invoke("glGetUniformIndices",a0,a1,a2);}
    // the same two as the libGDX of the GOG copy names them
    public java.lang.String glGetActiveAttrib(int a0,int a1,java.nio.IntBuffer a2,java.nio.Buffer a3){return glGetActiveAttrib(a0,a1,a2,(java.nio.IntBuffer)a3);}
    public java.lang.String glGetActiveUniform(int a0,int a1,java.nio.IntBuffer a2,java.nio.Buffer a3){return glGetActiveUniform(a0,a1,a2,(java.nio.IntBuffer)a3);}
    public void glGetActiveUniformsiv(int a0,int a1,java.nio.IntBuffer a2,int a3,java.nio.IntBuffer a4){d.invoke("glGetActiveUniformsiv",a0,a1,a2,a3,a4);}
    public int glGetUniformBlockIndex(int a0,java.lang.String a1){return (Integer)d.invoke("glGetUniformBlockIndex",a0,a1);}
    public void glGetActiveUniformBlockiv(int a0,int a1,int a2,java.nio.IntBuffer a3){d.invoke("glGetActiveUniformBlockiv",a0,a1,a2,a3);}
    public void glGetActiveUniformBlockName(int a0,int a1,java.nio.Buffer a2,java.nio.Buffer a3){d.invoke("glGetActiveUniformBlockName",a0,a1,a2,a3);}
    public java.lang.String glGetActiveUniformBlockName(int a0,int a1){return (java.lang.String)d.invoke("glGetActiveUniformBlockName",a0,a1);}
    public void glUniformBlockBinding(int a0,int a1,int a2){d.invoke("glUniformBlockBinding",a0,a1,a2);}
    public void glDrawArraysInstanced(int a0,int a1,int a2,int a3){d.invoke("glDrawArraysInstanced",a0,a1,a2,a3);}
    public void glDrawElementsInstanced(int a0,int a1,int a2,int a3,int a4){d.invoke("glDrawElementsInstanced",a0,a1,a2,a3,a4);}
    public void glGetInteger64v(int a0,java.nio.LongBuffer a1){d.invoke("glGetInteger64v",a0,a1);}
    public void glGetBufferParameteri64v(int a0,int a1,java.nio.LongBuffer a2){d.invoke("glGetBufferParameteri64v",a0,a1,a2);}
    public void glGenSamplers(int a0,int[] a1,int a2){d.invoke("glGenSamplers",a0,a1,a2);}
    public void glGenSamplers(int a0,java.nio.IntBuffer a1){d.invoke("glGenSamplers",a0,a1);}
    public void glDeleteSamplers(int a0,int[] a1,int a2){d.invoke("glDeleteSamplers",a0,a1,a2);}
    public void glDeleteSamplers(int a0,java.nio.IntBuffer a1){d.invoke("glDeleteSamplers",a0,a1);}
    public boolean glIsSampler(int a0){return (Boolean)d.invoke("glIsSampler",a0);}
    public void glBindSampler(int a0,int a1){d.invoke("glBindSampler",a0,a1);}
    public void glSamplerParameteri(int a0,int a1,int a2){d.invoke("glSamplerParameteri",a0,a1,a2);}
    public void glSamplerParameteriv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glSamplerParameteriv",a0,a1,a2);}
    public void glSamplerParameterf(int a0,int a1,float a2){d.invoke("glSamplerParameterf",a0,a1,a2);}
    public void glSamplerParameterfv(int a0,int a1,java.nio.FloatBuffer a2){d.invoke("glSamplerParameterfv",a0,a1,a2);}
    public void glGetSamplerParameteriv(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glGetSamplerParameteriv",a0,a1,a2);}
    public void glGetSamplerParameterfv(int a0,int a1,java.nio.FloatBuffer a2){d.invoke("glGetSamplerParameterfv",a0,a1,a2);}
    public void glVertexAttribDivisor(int a0,int a1){d.invoke("glVertexAttribDivisor",a0,a1);}
    public void glBindTransformFeedback(int a0,int a1){d.invoke("glBindTransformFeedback",a0,a1);}
    public void glDeleteTransformFeedbacks(int a0,int[] a1,int a2){d.invoke("glDeleteTransformFeedbacks",a0,a1,a2);}
    public void glDeleteTransformFeedbacks(int a0,java.nio.IntBuffer a1){d.invoke("glDeleteTransformFeedbacks",a0,a1);}
    public void glGenTransformFeedbacks(int a0,int[] a1,int a2){d.invoke("glGenTransformFeedbacks",a0,a1,a2);}
    public void glGenTransformFeedbacks(int a0,java.nio.IntBuffer a1){d.invoke("glGenTransformFeedbacks",a0,a1);}
    public boolean glIsTransformFeedback(int a0){return (Boolean)d.invoke("glIsTransformFeedback",a0);}
    public void glPauseTransformFeedback(){d.invoke("glPauseTransformFeedback");}
    public void glResumeTransformFeedback(){d.invoke("glResumeTransformFeedback");}
    public void glProgramParameteri(int a0,int a1,int a2){d.invoke("glProgramParameteri",a0,a1,a2);}
    public void glInvalidateFramebuffer(int a0,int a1,java.nio.IntBuffer a2){d.invoke("glInvalidateFramebuffer",a0,a1,a2);}
    public void glInvalidateSubFramebuffer(int a0,int a1,java.nio.IntBuffer a2,int a3,int a4,int a5,int a6){d.invoke("glInvalidateSubFramebuffer",a0,a1,a2,a3,a4,a5,a6);}
}
