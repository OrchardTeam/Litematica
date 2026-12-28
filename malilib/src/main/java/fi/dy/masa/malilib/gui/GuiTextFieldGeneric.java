package fi.dy.masa.malilib.gui;

import fi.dy.masa.eagler.Keyboard;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiTextField;
import net.lax1dude.eaglercraft.v1_8.opengl.GlStateManager;

public class GuiTextFieldGeneric extends GuiTextField
{
    private final int fieldHeight;

    public GuiTextFieldGeneric(int x, int y, int width, int height, FontRenderer fontrenderer)
    {
        super(0, fontrenderer, x, y, width, height);

        this.fieldHeight = height;
        this.setMaxStringLength(256);
    }

    @Override
    protected boolean isVanilla()
    {
        return true;
    }

    public boolean onMouseClicked(int mouseX, int mouseY, int mouseButton)
    {
        super.mouseClicked(mouseX, mouseY, mouseButton);

        if (mouseButton == 1 && this.isMouseOver(mouseX, mouseY))
        {
            this.setText("");
            this.setFocused(true);
            return true;
        }

        return this.isMouseOver(mouseX, mouseY);
    }

    public boolean isMouseOver(int mouseX, int mouseY)
    {
        return mouseX >= this.xPosition && mouseX < this.xPosition + this.getWidth() &&
               mouseY >= this.yPosition && mouseY < this.yPosition + this.fieldHeight;
    }

    @Override
    public void setFocused(boolean isFocusedIn)
    {
        boolean wasFocused = this.isFocused();
        super.setFocused(isFocusedIn);

        if (this.isFocused() != wasFocused)
        {
            Keyboard.enableRepeatEvents(this.isFocused());
        }
    }

    public GuiTextFieldGeneric setZLevel(float zLevel)
    {
        this.zLevel = zLevel;
        return this;
    }

    @Override
    public void drawTextBox()
    {
        if (this.zLevel != 0)
        {
            GlStateManager.pushMatrix();
            GlStateManager.translate(0, 0, this.zLevel);

            super.drawTextBox();

            GlStateManager.popMatrix();
        }
        else
        {
            super.drawTextBox();
        }
    }
}
