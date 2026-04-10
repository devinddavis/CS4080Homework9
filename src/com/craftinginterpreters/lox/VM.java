package com.craftinginterpreters.lox;

public class VM {
    private Chunk chunk;
    private int ip;
    private final Object[] stack = new Object[256];
    private int stackTop;

    public VM() { resetStack(); }
    private void resetStack() { stackTop = 0; }
    private void push(Object value) { stack[stackTop] = value; stackTop++; }
    private Object pop() { stackTop--; return stack[stackTop]; }

    private boolean isTruthy(Object value) {
        if (value == null) return false;
        if (value instanceof Boolean) return (boolean)value;
        return true;
    }

    private boolean isEqual(Object a, Object b) {
        if (a == null && b == null) return true;
        if (a == null) return false;
        return a.equals(b);
    }

    public void interpret(Chunk chunk) {
        this.chunk = chunk;
        this.ip = 0;
        run();
    }

    private void run() {
        while (true) {
            if (ip >= chunk.code.size()) return;
            byte instruction = chunk.code.get(ip);
            ip++;

            OpCode op = OpCode.values()[instruction];
            switch (op) {
                case OP_CONSTANT:
                    int constantIndex = Byte.toUnsignedInt(chunk.code.get(ip++));
                    push(chunk.constants.values.get(constantIndex));
                    break;
                case OP_NIL: push(null); break;
                case OP_TRUE: push(true); break;
                case OP_FALSE: push(false); break;
                case OP_EQUAL:
                    Object bVal = pop(); Object aVal = pop();
                    push(isEqual(aVal, bVal));
                    break;
                case OP_GREATER:
                    double bGt = (double)pop(); double aGt = (double)pop();
                    push(aGt > bGt);
                    break;
                case OP_LESS:
                    double bLt = (double)pop(); double aLt = (double)pop();
                    push(aLt < bLt);
                    break;
                case OP_ADD:
                    Object bAdd = pop(); Object aAdd = pop();
                    if (aAdd instanceof String && bAdd instanceof String) {
                        push((String)aAdd + (String)bAdd);
                    } else if (aAdd instanceof Double && bAdd instanceof Double) {
                        push((double)aAdd + (double)bAdd);
                    } else {
                        System.err.println("Operands must be two numbers or two strings.");
                        return;
                    }
                    break;
                case OP_SUBTRACT:
                    double bSub = (double)pop(); double aSub = (double)pop();
                    push(aSub - bSub);
                    break;
                case OP_MULTIPLY:
                    double bMul = (double)pop(); double aMul = (double)pop();
                    push(aMul * bMul);
                    break;
                case OP_DIVIDE:
                    double bDiv = (double)pop(); double aDiv = (double)pop();
                    push(aDiv / bDiv);
                    break;
                case OP_NOT:
                    push(!isTruthy(pop()));
                    break;
                case OP_NEGATE:
                    push(-(double)pop());
                    break;
                case OP_RETURN:
                    System.out.println(pop());
                    return;
            }
        }
    }
}