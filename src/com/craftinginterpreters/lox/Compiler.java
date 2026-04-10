package com.craftinginterpreters.lox;

public class Compiler {
    private final Scanner scanner;
    private final Chunk chunk;
    private Token current;
    private Token previous;
    private boolean hadError = false;
    private boolean panicMode = false;

    public Compiler(String source, Chunk chunk) {
        this.scanner = new Scanner(source);
        this.chunk = chunk;
    }

    public boolean compile() {
        advance();
        expression();
        consume(TokenType.EOF, "Expect end of expression.");
        emitByte(OpCode.OP_RETURN.ordinal());
        return !hadError;
    }

    private void advance() {
        previous = current;
        while (true) {
            current = scanner.scanToken();
            if (current.type != TokenType.ERROR) break;
            errorAtCurrent(current.text);
        }
    }

    private void consume(TokenType type, String message) {
        if (current.type == type) { advance(); return; }
        errorAtCurrent(message);
    }

    private void emitByte(int byteVal) { chunk.writeChunk((byte) byteVal, previous.line); }
    private void emitBytes(int byte1, int byte2) { emitByte(byte1); emitByte(byte2); }

    private void expression() { parsePrecedence(Precedence.ASSIGNMENT); }

    private void literal() {
        switch (previous.type) {
            case FALSE: emitByte(OpCode.OP_FALSE.ordinal()); break;
            case NIL: emitByte(OpCode.OP_NIL.ordinal()); break;
            case TRUE: emitByte(OpCode.OP_TRUE.ordinal()); break;
            default: return;
        }
    }

    private void number() {
        double value = Double.parseDouble(previous.text);
        emitBytes(OpCode.OP_CONSTANT.ordinal(), chunk.addConstant(value));
    }

    private void string() {
        String value = previous.text.substring(1, previous.text.length() - 1);
        emitBytes(OpCode.OP_CONSTANT.ordinal(), chunk.addConstant(value));
    }

    private void grouping() {
        expression();
        consume(TokenType.RIGHT_PAREN, "Expect right parenthesis after expression.");
    }

    private void unary() {
        TokenType operatorType = previous.type;
        parsePrecedence(Precedence.UNARY);
        if (operatorType == TokenType.MINUS) emitByte(OpCode.OP_NEGATE.ordinal());
        else if (operatorType == TokenType.BANG) emitByte(OpCode.OP_NOT.ordinal());
    }

    private void binary() {
        TokenType operatorType = previous.type;
        ParseRule rule = getRule(operatorType);
        parsePrecedence(Precedence.values()[rule.precedence.ordinal() + 1]);

        switch (operatorType) {
            case BANG_EQUAL: emitBytes(OpCode.OP_EQUAL.ordinal(), OpCode.OP_NOT.ordinal()); break;
            case EQUAL_EQUAL: emitByte(OpCode.OP_EQUAL.ordinal()); break;
            case GREATER: emitByte(OpCode.OP_GREATER.ordinal()); break;
            case GREATER_EQUAL: emitBytes(OpCode.OP_LESS.ordinal(), OpCode.OP_NOT.ordinal()); break;
            case LESS: emitByte(OpCode.OP_LESS.ordinal()); break;
            case LESS_EQUAL: emitBytes(OpCode.OP_GREATER.ordinal(), OpCode.OP_NOT.ordinal()); break;
            case PLUS: emitByte(OpCode.OP_ADD.ordinal()); break;
            case MINUS: emitByte(OpCode.OP_SUBTRACT.ordinal()); break;
            case STAR: emitByte(OpCode.OP_MULTIPLY.ordinal()); break;
            case SLASH: emitByte(OpCode.OP_DIVIDE.ordinal()); break;
            default: return;
        }
    }

    private void parsePrecedence(Precedence precedence) {
        advance();
        Runnable prefixRule = getRule(previous.type).prefix;
        if (prefixRule == null) { error("Expect expression."); return; }
        prefixRule.run();

        while (precedence.ordinal() <= getRule(current.type).precedence.ordinal()) {
            advance();
            Runnable infixRule = getRule(previous.type).infix;
            infixRule.run();
        }
    }

    private ParseRule getRule(TokenType type) {
        switch (type) {
            case LEFT_PAREN: return new ParseRule(this::grouping, null, Precedence.NONE);
            case MINUS: return new ParseRule(this::unary, this::binary, Precedence.TERM);
            case PLUS: return new ParseRule(null, this::binary, Precedence.TERM);
            case SLASH: return new ParseRule(null, this::binary, Precedence.FACTOR);
            case STAR: return new ParseRule(null, this::binary, Precedence.FACTOR);
            case BANG: return new ParseRule(this::unary, null, Precedence.NONE);
            case BANG_EQUAL: return new ParseRule(null, this::binary, Precedence.EQUALITY);
            case EQUAL_EQUAL: return new ParseRule(null, this::binary, Precedence.EQUALITY);
            case GREATER: return new ParseRule(null, this::binary, Precedence.COMPARISON);
            case GREATER_EQUAL: return new ParseRule(null, this::binary, Precedence.COMPARISON);
            case LESS: return new ParseRule(null, this::binary, Precedence.COMPARISON);
            case LESS_EQUAL: return new ParseRule(null, this::binary, Precedence.COMPARISON);
            case NIL: return new ParseRule(this::literal, null, Precedence.NONE);
            case TRUE: return new ParseRule(this::literal, null, Precedence.NONE);
            case FALSE: return new ParseRule(this::literal, null, Precedence.NONE);
            case NUMBER: return new ParseRule(this::number, null, Precedence.NONE);
            case STRING: return new ParseRule(this::string, null, Precedence.NONE);
            default: return new ParseRule(null, null, Precedence.NONE);
        }
    }

    private void errorAtCurrent(String message) { errorAt(current, message); }
    private void error(String message) { errorAt(previous, message); }
    private void errorAt(Token token, String message) {
        if (panicMode) return;
        panicMode = true;
        System.err.println("[line " + token.line + "] Error: " + message);
        hadError = true;
    }

    private static class ParseRule {
        Runnable prefix; Runnable infix; Precedence precedence;
        ParseRule(Runnable prefix, Runnable infix, Precedence precedence) {
            this.prefix = prefix; this.infix = infix; this.precedence = precedence;
        }
    }
}