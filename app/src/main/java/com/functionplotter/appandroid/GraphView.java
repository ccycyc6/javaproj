package com.functionplotter.appandroid;
//hello

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;

import com.functionplotter.coordinate.CoordinateSystem;
import com.functionplotter.drawing.GraphRenderer;
import com.functionplotter.parser.ExpressionParser;

public class GraphView extends View {

    private GraphRenderer renderer;
    private CoordinateSystem coordinateSystem;
    private ExpressionParser parser;

    private String currentFunction = "";

    // 三个构造函数
    public GraphView(Context context) {
        super(context);
        init();
    }

    public GraphView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public GraphView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        // 初始化坐标系统
        coordinateSystem = new CoordinateSystem(-10.0, 10.0, -10.0, 10.0, 0, 0);

        // 初始化 GraphRenderer
        renderer = new GraphRenderer(coordinateSystem);

        // 初始化表达式解析器
        parser = new ExpressionParser();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (coordinateSystem != null) {
            coordinateSystem.setScreenSize(w, h);
        }
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (renderer != null) {
            renderer.render(canvas, getWidth(), getHeight());
        }
    }

    /**
     * 绘制函数
     */
    public void plotFunction(String function) {
        this.currentFunction = function;

        if (function == null || function.trim().isEmpty()) {
            clear();
            return;
        }

        // 设置到 ExpressionParser
        parser.setExpression(0, function);

        if (!parser.isValid(0)) {
            renderer.clearAllFunctions();
            invalidate();
            return;
        }

        // 生成 x 采样点
        double start = coordinateSystem.getXMin();
        double end = coordinateSystem.getXMax();
        double step = (end - start) / 1000.0;  // 高精度绘制

        double[] xValues = generateXValues(start, end, step);
        double[] yValues = parser.evaluateRange(0, xValues);

        // 设置给 GraphRenderer 绘制
        renderer.setFunctionData(0, xValues, yValues);

        invalidate();  // 触发重绘
    }

    /**
     * 清除图像
     */
    public void clear() {
        this.currentFunction = "";
        renderer.clearAllFunctions();
        invalidate();
    }

    private double[] generateXValues(double start, double end, double step) {
        int count = (int)((end - start) / step) + 1;
        double[] xs = new double[count];
        for (int i = 0; i < count; i++) {
            xs[i] = start + i * step;
        }
        return xs;
    }
}
