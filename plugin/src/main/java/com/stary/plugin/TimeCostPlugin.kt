package com.stary.plugin

import com.android.build.api.instrumentation.FramesComputationMode
import com.android.build.api.instrumentation.InstrumentationScope
import com.android.build.api.variant.AndroidComponentsExtension
import com.example.annotations.MethodTimeCost
import org.gradle.api.Plugin
import org.gradle.api.Project

class TimeCostPlugin : Plugin<Project> {


    companion object{
        //当前函数运行时间大于mThreshold阈值时判定为耗时函数，单位ms
        var mThreshold:Long = -1L
        //当package有值时，只打印package包内的耗时函数
        var mPackageName:String = ""
        var includePackages: Set<String> = emptySet() // 需要包含的包名
        var excludePackages: Set<String> = emptySet() // 需要排除的包名
        //是否过滤当前线程是主线程
        var shouldLogMainThreadOnly:Boolean = false
    }



    override fun apply(project: Project) {

        val methodTimeCost = project.extensions.create("methodTimeCost",TimeCostExtension::class.java)
        //通过project构建完成后获取methodTimeCost扩展中的赋值情况
        project.afterEvaluate {
            project1->
            if(methodTimeCost.threshold>=0){
                mThreshold = methodTimeCost.threshold
            }
            if(methodTimeCost.appPackage.isNotEmpty()){
                mPackageName = methodTimeCost.appPackage
            }
            includePackages = methodTimeCost.includePackages
            excludePackages = methodTimeCost.excludePackages
            shouldLogMainThreadOnly = methodTimeCost.shouldLogMainThreadOnly
        }
        //注册Transform
        //老版本的Transform是注册在AppExtension中的，新版本则是注册在AndroidComponentsExtension中
        val androidComponents = project.extensions.getByType(AndroidComponentsExtension::class.java)
        androidComponents.onVariants { variant ->
            variant.instrumentation.transformClassesWith(
                TimeCostTransform::class.java,
                    InstrumentationScope.PROJECT) {}
            variant.instrumentation.setAsmFramesComputationMode(
                    FramesComputationMode.COMPUTE_FRAMES_FOR_INSTRUMENTED_METHODS
            )
        }
    }

}