package com.stary.plugin

import com.android.build.api.instrumentation.*
import org.objectweb.asm.ClassVisitor

abstract class TimeCostTransform: AsmClassVisitorFactory<InstrumentationParameters.None> {

    companion object{
        const val TAG = "TimeCostTransform"


    }
    override fun createClassVisitor(classContext: ClassContext, nextClassVisitor: ClassVisitor): ClassVisitor {
        //println("$TAG createClassVisitor----> ${classContext.currentClassData.className}")
        return TimeCostClassVisitor(nextClassVisitor,classContext.currentClassData.className,TimeCostPlugin.includePackages,
            TimeCostPlugin.excludePackages,TimeCostPlugin.shouldLogMainThreadOnly)
    }

    //对所有class文件都进行插桩处理
    override fun isInstrumentable(classData: ClassData): Boolean {
        //println("$TAG isInstrumentable----> ${classData.className}")
        return true
    }


    //自动增量编译，就是第一次会全部编译，后面只有更改了才编译，可通过观察打印信息
}
