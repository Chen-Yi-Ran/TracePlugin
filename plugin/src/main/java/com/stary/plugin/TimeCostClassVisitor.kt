package com.stary.plugin


import org.gradle.internal.impldep.com.esotericsoftware.minlog.Log
import org.objectweb.asm.AnnotationVisitor
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.Label
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type
import org.objectweb.asm.commons.AdviceAdapter
import org.objectweb.asm.commons.AdviceAdapter.AASTORE
import org.objectweb.asm.commons.AdviceAdapter.ALOAD
import org.objectweb.asm.commons.AdviceAdapter.ASTORE
import org.objectweb.asm.commons.AdviceAdapter.DUP
import org.objectweb.asm.commons.AdviceAdapter.ICONST_3
import org.objectweb.asm.commons.AdviceAdapter.ICONST_4
import org.objectweb.asm.commons.AdviceAdapter.ICONST_5
import org.objectweb.asm.commons.AdviceAdapter.IFLE
import org.objectweb.asm.commons.AdviceAdapter.INVOKESTATIC
import org.objectweb.asm.commons.AdviceAdapter.INVOKEVIRTUAL
import org.objectweb.asm.commons.AdviceAdapter.LCMP
import org.objectweb.asm.commons.AdviceAdapter.LLOAD
import org.objectweb.asm.commons.AdviceAdapter.LSTORE
import org.objectweb.asm.commons.AdviceAdapter.LSUB

class TimeCostClassVisitor(
    nextVisitor: ClassVisitor,
    private val className: String,
    private val includePackages: Set<String>,
    private val excludePackages: Set<String>,
    private val shouldLogMainThreadOnly: Boolean
) : ClassVisitor(Opcodes.ASM9, nextVisitor) {
    companion object {
        const val TAG = "TimeCostClassVisitor"
    }

    private var startTime: Int = 0
    private var endTime: Int = 0
    private var costTime: Int = 0
    private var thisMethodStack: Int = 0

    override fun visitMethod(
        access: Int,
        name: String?,
        descriptor: String?,
        signature: String?,
        exceptions: Array<out String>?
    ): MethodVisitor {
        if (!shouldInstrumentClass()) {
            return super.visitMethod(access, name, descriptor, signature, exceptions)
        }

        val methodVisitor = super.visitMethod(access, name, descriptor, signature, exceptions)
        val newMethodVisitor =
            object : AdviceAdapter(Opcodes.ASM9, methodVisitor, access, name, descriptor) {


                override fun visitAnnotation(
                    descriptor: String?,
                    visible: Boolean
                ): AnnotationVisitor {

                    println("print annotation----descriptor---${descriptor}---visible---${visible}")
                    return super.visitAnnotation(descriptor, visible)
                }


                @Override
                override fun onMethodEnter() {
                    println("$TAG onMethodEnter-----> name $name className $className")
                    // 方法开始
                    if (isNeedVisiMethod(name)) {
                        //long startTime = System.currentTimeMillis()
                        mv.visitMethodInsn(
                            Opcodes.INVOKESTATIC,
                            "java/lang/System",
                            "currentTimeMillis",
                            "()J",
                            false
                        );
                        startTime = newLocal(Type.LONG_TYPE)
                        mv.visitVarInsn(Opcodes.LSTORE, startTime)

                    }
                    super.onMethodEnter();
                }
                

                @Override
                override fun onMethodExit(opcode: Int) {
                    // 方法结束
                    println("$TAG onMethodExit-----> name $name className $className opcode $opcode")
                    if (!isNeedVisiMethod(name)) return

                    //如果 shouldMainThreadOnly为false，直接走原有逻辑
                    if (!shouldLogMainThreadOnly()) {
                        insertOriginLoggingCode()
                        super.onMethodExit(opcode)
                        return
                    }

                    val skipLabel = Label()
                    val logLabel = Label()

// Looper myLooper = Looper.myLooper();
                    mv.visitMethodInsn(
                        INVOKESTATIC,
                        "android/os/Looper",
                        "myLooper",
                        "()Landroid/os/Looper;",
                        false
                    )
                    val myLooperLocal = newLocal(Type.getObjectType("android/os/Looper"))
                    mv.visitVarInsn(ASTORE, myLooperLocal)

// Looper mainLooper = Looper.getMainLooper();
                    mv.visitMethodInsn(
                        INVOKESTATIC,
                        "android/os/Looper",
                        "getMainLooper",
                        "()Landroid/os/Looper;",
                        false
                    )
                    val mainLooperLocal = newLocal(Type.getObjectType("android/os/Looper"))
                    mv.visitVarInsn(ASTORE, mainLooperLocal)

// if (myLooper == null) goto skipLabel;
                    mv.visitVarInsn(ALOAD, myLooperLocal)
                    mv.visitJumpInsn(IFNULL, skipLabel)

// if (myLooper == mainLooper) goto logLabel
                    mv.visitVarInsn(ALOAD, myLooperLocal)
                    mv.visitVarInsn(ALOAD, mainLooperLocal)
                    mv.visitJumpInsn(IF_ACMPEQ, logLabel)

// else goto skipLabel
                    mv.visitJumpInsn(GOTO, skipLabel)

// —————— 日志打印分支开始 ——————

// 标记 logLabel 的位置
                    mv.visitLabel(logLabel)

// 插入原始日志打印逻辑
                    insertOriginLoggingCode()

// 跳过标记
                    mv.visitLabel(skipLabel)


                    super.onMethodExit(opcode);
                }

                private fun insertOriginLoggingCodeAndGetLabel(): Label {
                    val label = Label()
                    mv.visitLabel(label)
                    insertOriginLoggingCode()
                    return label
                }

                private fun insertOriginLoggingCode() {


                    //long endTime = System.currentTimeMillis();
                    //表示调用静态方法System.currentTimeMillis() 的返回值（一个 long 类型的时间戳）会被压入操作数栈顶
                    mv.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "java/lang/System",
                        "currentTimeMillis",
                        "()J",
                        false
                    );
                    //创建了一个新的局部变量槽，用于存储 long 类型的值，newLocal 方法会返回这个局部变量的索引（index），并将其赋值给 endTime
                    endTime = newLocal(Type.LONG_TYPE)
                    //System.currentTimeMillis() 的返回值从操作数栈被存储到局部变量 endTime
                    mv.visitVarInsn(Opcodes.LSTORE, endTime)

                    //long costTime = endTime - startTime;
                    //从局部变量表中加载 endTime 的值到操作数栈
                    mv.visitVarInsn(LLOAD, endTime)
                    //从局部变量表中加载 startTime 的值到操作数栈
                    mv.visitVarInsn(LLOAD, startTime)
                    //操作数栈顶的两个 long 值会被弹出并相减（栈顶的值减去次栈顶的值），结果再被压入操作数栈
                    mv.visitInsn(LSUB)
                    costTime = newLocal(Type.LONG_TYPE)
                    //将操作数栈顶的 long 值存储到局部变量表中
                    mv.visitVarInsn(LSTORE, costTime)

                    //判断costTime是否大于阈值
                    mv.visitVarInsn(LLOAD, costTime)
                    mv.visitLdcInsn((TimeCostPlugin.mThreshold).toLong())
                    mv.visitInsn(LCMP)

                    //if costTime <= sThreshold,就跳到end标记处，否则继续往下执行
                    val end: Label = Label()
                    mv.visitJumpInsn(IFLE, end)

                    //StackTraceElement thisMethodStack = (new Exception()).getStackTrace()[0]
                    mv.visitTypeInsn(Opcodes.NEW, "java/lang/Exception")
                    mv.visitInsn(Opcodes.DUP)
                    mv.visitMethodInsn(
                        Opcodes.INVOKESPECIAL,
                        "java/lang/Exception",
                        "<init>",
                        "()V",
                        false
                    );
                    mv.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        "java/lang/Exception",
                        "getStackTrace",
                        "()[Ljava/lang/StackTraceElement;",
                        false
                    );
                    mv.visitInsn(Opcodes.ICONST_0);
                    mv.visitInsn(Opcodes.AALOAD);
                    thisMethodStack = newLocal(Type.getType(StackTraceElement::class.java))
                    mv.visitVarInsn(ASTORE, thisMethodStack);

                    /**
                     * Log.e("TimeCost", String.format(
                     *                             "===> %s.%s(%s:%s)方法耗时 %d ms",
                     *                             thisMethodStack.getClassName(), //类的全限定名称
                     *                             thisMethodStack.getMethodName(),//方法名
                     *                             thisMethodStack.getFileName(),  //类文件名称
                     *                             thisMethodStack.getLineNumber(),//行号
                     *                             costTime                        //方法耗时
                     *                     )
                     *             );
                     */

                    mv.visitLdcInsn("MethodTimeCost")
                    mv.visitLdcInsn("===> %s.%s(%s:%s)\u65b9\u6cd5\u8017\u65f6 %d ms,线程名称：%s")
                    mv.visitLdcInsn(6)
                    mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object")
                    mv.visitInsn(Opcodes.DUP)
                    mv.visitInsn(Opcodes.ICONST_0)
                    mv.visitVarInsn(ALOAD, thisMethodStack)
                    mv.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        "java/lang/StackTraceElement",
                        "getClassName",
                        "()Ljava/lang/String;",
                        false
                    );
                    mv.visitInsn(Opcodes.AASTORE)
                    mv.visitInsn(Opcodes.DUP)
                    mv.visitInsn(Opcodes.ICONST_1)
                    mv.visitVarInsn(ALOAD, thisMethodStack);
                    mv.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        "java/lang/StackTraceElement",
                        "getMethodName",
                        "()Ljava/lang/String;",
                        false
                    );
                    mv.visitInsn(Opcodes.AASTORE)
                    mv.visitInsn(Opcodes.DUP)
                    mv.visitInsn(Opcodes.ICONST_2)
                    mv.visitVarInsn(ALOAD, thisMethodStack)
                    mv.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        "java/lang/StackTraceElement",
                        "getFileName",
                        "()Ljava/lang/String;",
                        false
                    );
                    mv.visitInsn(AASTORE);
                    mv.visitInsn(DUP);
                    mv.visitInsn(ICONST_3);
                    mv.visitVarInsn(ALOAD, thisMethodStack)
                    mv.visitMethodInsn(
                        Opcodes.INVOKEVIRTUAL,
                        "java/lang/StackTraceElement",
                        "getLineNumber",
                        "()I",
                        false
                    );
                    mv.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "java/lang/Integer",
                        "valueOf",
                        "(I)Ljava/lang/Integer;",
                        false
                    );
                    mv.visitInsn(AASTORE);
                    mv.visitInsn(DUP);
                    mv.visitInsn(ICONST_4)
                    mv.visitVarInsn(Opcodes.LLOAD, costTime)
                    mv.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "java/lang/Long",
                        "valueOf",
                        "(J)Ljava/lang/Long;",
                        false
                    )
                    mv.visitInsn(Opcodes.AASTORE)

                    mv.visitInsn(DUP)
                    mv.visitInsn(ICONST_5)
                    //获取当前线程名称
                    mv.visitMethodInsn(
                        INVOKESTATIC,
                        "java/lang/Thread",
                        "currentThread",
                        "()Ljava/lang/Thread;",
                        false
                    )
                    mv.visitMethodInsn(
                        INVOKEVIRTUAL,
                        "java/lang/Thread",
                        "getName",
                        "()Ljava/lang/String;",
                        false
                    )
                    mv.visitInsn(Opcodes.AASTORE)

                    mv.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "java/lang/String",
                        "format",
                        "(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;",
                        false
                    );
                    mv.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        "android/util/Log",
                        "i",
                        "(Ljava/lang/String;Ljava/lang/String;)I",
                        false
                    );
                    mv.visitInsn(Opcodes.POP);

                    //end标记处，即方法的末尾
                    mv.visitLabel(end)


                }

            }
        return newMethodVisitor
    }


    //排除特定方法名 <clinit>类的静态初始化方法 <init>类的实例初始化方法
    private fun isNeedVisiMethod(name: String?): Boolean {
        return name != "<clinit>" && name != "<init>"
    }


    private fun shouldInstrumentClass(): Boolean {
        // 排除指定的包
        if (excludePackages.isNotEmpty()) {
            for (excludePackage in excludePackages) {
                if (className.startsWith(excludePackage)) {
                    return false
                }
            }
        }

        // 包含指定的包
        if (includePackages.isNotEmpty()) {
            for (includePackage in includePackages) {
                if (className.startsWith(includePackage)) {
                    return true
                }
            }
            return false
        }

        // 默认插桩
        return true
    }

    private fun shouldLogMainThreadOnly(): Boolean {
        return TimeCostPlugin.shouldLogMainThreadOnly
    }


}