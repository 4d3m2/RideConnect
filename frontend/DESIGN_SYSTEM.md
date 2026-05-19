# RideConnect Design System

A comprehensive guide to maintain visual and interaction consistency across the RideConnect application.

## Table of Contents

1. [Color Palette](#color-palette)
2. [Typography](#typography)
3. [Spacing & Layout](#spacing--layout)
4. [Component Patterns](#component-patterns)
5. [Forms & Inputs](#forms--inputs)
6. [Buttons & Actions](#buttons--actions)
7. [Cards & Containers](#cards--containers)
8. [States & Interactions](#states--interactions)
9. [Accessibility Guidelines](#accessibility-guidelines)
10. [Implementation Guide](#implementation-guide)

---

## Color Palette

The RideConnect application uses a neutral-first design system with semantic colors. Colors are defined as CSS custom properties in `src/app/globals.css` using OKLCH color space (modern, perceptually uniform color system).

### Light Mode (Default)

| Token | OKLCH Value | Hex Equivalent | Usage |
|-------|-------------|---|---------|
| `--background` | `oklch(1 0 0)` | `#ffffff` | Page backgrounds, main content area |
| `--foreground` | `oklch(0.145 0 0)` | `#1a1a1a` | Primary text color |
| `--card` | `oklch(1 0 0)` | `#ffffff` | Card backgrounds, panels |
| `--card-foreground` | `oklch(0.145 0 0)` | `#1a1a1a` | Card text |
| `--primary` | `oklch(0.205 0 0)` | `#333333` | Primary actions, emphasis |
| `--primary-foreground` | `oklch(0.985 0 0)` | `#fafafa` | Text on primary backgrounds |
| `--secondary` | `oklch(0.97 0 0)` | `#f5f5f5` | Secondary containers, backgrounds |
| `--secondary-foreground` | `oklch(0.205 0 0)` | `#333333` | Text on secondary backgrounds |
| `--muted` | `oklch(0.97 0 0)` | `#f5f5f5` | Disabled, muted elements |
| `--muted-foreground` | `oklch(0.556 0 0)` | `#8a8a8a` | Muted text, secondary labels |
| `--border` | `oklch(0.922 0 0)` | `#ebebeb` | Dividers, borders |
| `--input` | `oklch(0.922 0 0)` | `#ebebeb` | Input field backgrounds |
| `--ring` | `oklch(0.708 0 0)` | `#b3b3b3` | Focus rings, active states |
| `--destructive` | `oklch(0.577 0.245 27.325)` | `#cc4444` | Error states, danger actions |
| `--accent` | `oklch(0.97 0 0)` | `#f5f5f5` | Highlights, attention elements |

### Dark Mode

Dark mode inverses the contrast while maintaining WCAG AA readability standards:

- Background becomes dark (`oklch(0.145 0 0)` - `#1a1a1a`)
- Foreground becomes light (`oklch(0.985 0 0)` - `#fafafa`)
- Primary becomes light for button contrast
- Secondary and muted become darker for distinction

**How to implement dark mode:** Add the `.dark` class to the `<html>` element or root wrapper.

### Usage Guidelines

- **Always use CSS variables, never hardcoded colors**
  - ✅ `className="bg-background text-foreground"`
  - ❌ `className="bg-white text-black"`

- **Text Colors:**
  - Use `text-foreground` for primary text (90%+ of body text)
  - Use `text-muted-foreground` for secondary labels, hints, metadata
  - Use `text-card-foreground` for text inside cards

- **Interactive Elements:**
  - Use `bg-primary text-primary-foreground` for primary buttons
  - Use `bg-secondary text-secondary-foreground` for secondary actions
  - Use `bg-destructive text-destructive-foreground` for delete/error actions

- **Backgrounds:**
  - Use `bg-background` for main page background
  - Use `bg-card` for cards, panels, modals
  - Use `bg-secondary` for subtle highlights, separators

---

## Typography

### Font Families

The application uses **Geist** as the primary font family, with fallbacks:

```css
--font-sans: 'Geist', 'Geist Fallback', system-ui, sans-serif;
--font-mono: 'Geist Mono', 'Geist Mono Fallback', monospace;
```

Both fonts are loaded via Next.js Google Fonts and are optimized for readability.

### Type Scale

| Component | Size | Weight | Line Height | Usage |
|-----------|------|--------|-------------|-------|
| **H1** | `text-4xl` (36px) | 700 (bold) | `leading-tight` (1.25) | Page titles, main headings |
| **H2** | `text-3xl` (30px) | 700 (bold) | `leading-tight` (1.25) | Section headings, form titles |
| **H3** | `text-2xl` (24px) | 600 (semibold) | `leading-snug` (1.375) | Card titles, subsections |
| **H4** | `text-xl` (20px) | 600 (semibold) | `leading-snug` (1.375) | Form labels, component titles |
| **Body Large** | `text-base` (16px) | 400 (normal) | `leading-relaxed` (1.625) | Main body text, descriptions |
| **Body Small** | `text-sm` (14px) | 400 (normal) | `leading-relaxed` (1.625) | Secondary text, hints |
| **Micro** | `text-xs` (12px) | 500 (medium) | `leading-tight` (1.25) | Badges, captions, metadata |
| **Mono** | `text-sm` | 400 (normal) | `leading-normal` (1.5) | Code blocks, technical info |

### Font Application in Tailwind

```tsx
// Page Headings
<h1 className="text-4xl font-bold leading-tight">Welcome to RideConnect</h1>

// Section Headings
<h2 className="text-3xl font-bold leading-tight">Create Account</h2>

// Card Titles
<h3 className="text-2xl font-semibold leading-snug">Sign In</h3>

// Form Labels
<label className="text-base font-semibold">Email Address</label>

// Body Text
<p className="text-base leading-relaxed">
  Enter your credentials to access your account
</p>

// Secondary Text
<p className="text-sm text-muted-foreground leading-relaxed">
  Forgot your password?
</p>

// Captions
<span className="text-xs font-medium text-muted-foreground">
  Password must be at least 8 characters
</span>
```

### Text Balance & Optimization

Always use `text-balance` for headings and `text-pretty` for paragraphs to ensure optimal line breaks:

```tsx
<h1 className="text-4xl font-bold text-balance">Sign in to your account</h1>
<p className="text-base text-pretty">
  Welcome back to RideConnect. Enter your credentials...
</p>
```

---

## Spacing & Layout

### Spacing Scale

RideConnect uses Tailwind's standard spacing scale (based on 4px units):

| Token | Pixels | Usage |
|-------|--------|-------|
| `p-1` | 4px | Minimal spacing, icon padding |
| `p-2` | 8px | Compact spacing, small buttons |
| `p-3` | 12px | Form inputs, small components |
| `p-4` | 16px | Standard padding, section spacing |
| `p-6` | 24px | Card padding, larger sections |
| `p-8` | 32px | Page padding, major sections |
| `p-12` | 48px | Large sections, full-width spacing |

### Responsive Spacing

Use responsive prefixes for mobile-first design:

```tsx
// Mobile first, then larger screens
<div className="p-4 md:p-6 lg:p-8">
  Content
</div>

// Gap spacing for grids/flex
<div className="grid gap-4 md:gap-6">
  Items
</div>
```

### Layout Method Priority

When building layouts, follow this priority order:

1. **Flexbox** (90% of layouts)
   ```tsx
   <div className="flex items-center justify-between gap-4">
     <div>Left</div>
     <div>Right</div>
   </div>
   ```

2. **CSS Grid** (Complex 2D layouts)
   ```tsx
   <div className="grid grid-cols-3 gap-4">
     {/* Items */}
   </div>
   ```

3. **Position** (Only for overlays, modals, absolutely positioned elements)

### Common Layout Patterns

**Centered Content:**
```tsx
<div className="flex items-center justify-center min-h-screen">
  <div className="max-w-md w-full">Content</div>
</div>
```

**Stacked Vertical:**
```tsx
<div className="flex flex-col gap-4">
  <div>Item 1</div>
  <div>Item 2</div>
</div>
```

**Side-by-side:**
```tsx
<div className="grid grid-cols-2 gap-4">
  <div>Left</div>
  <div>Right</div>
</div>
```

**Responsive Grid:**
```tsx
<div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
  {/* Items */}
</div>
```

---

## Component Patterns

### Pattern: Form Container

```tsx
<Card>
  <CardHeader>
    <CardTitle>Sign In</CardTitle>
    <CardDescription>
      Enter your credentials to access your account
    </CardDescription>
  </CardHeader>
  <CardContent className="space-y-6">
    {/* Form fields */}
  </CardContent>
</Card>
```

### Pattern: Error State

```tsx
<Alert variant="destructive">
  <AlertCircle className="h-4 w-4" />
  <AlertDescription>
    <div className="font-semibold mb-1">Error Title</div>
    <p>Error message details here</p>
  </AlertDescription>
</Alert>
```

### Pattern: Loading State

```tsx
<div className="flex items-center justify-center p-8">
  <Spinner />
  <span className="ml-2 text-muted-foreground">Loading...</span>
</div>
```

### Pattern: Divider/Separator

```tsx
<div className="relative my-6">
  <div className="absolute inset-0 flex items-center">
    <div className="w-full border-t border-border" />
  </div>
  <div className="relative flex justify-center text-sm">
    <span className="px-2 bg-background text-muted-foreground">
      Or continue with
    </span>
  </div>
</div>
```

---

## Forms & Inputs

### Input Pattern

All form inputs should use the `Input` component from shadcn/ui:

```tsx
<FormField
  control={form.control}
  name="email"
  render={({ field }) => (
    <FormItem>
      <FormLabel>Email Address</FormLabel>
      <FormControl>
        <Input 
          placeholder="you@example.com" 
          type="email"
          disabled={isLoading}
          {...field} 
        />
      </FormControl>
      <FormMessage />
    </FormItem>
  )}
/>
```

### Input Styles

- **Default:** Light gray border, white background
- **Focus:** Blue ring (--ring color), border unchanged
- **Disabled:** Muted background, reduced text opacity
- **Error:** Red border, error message displayed below

### Form Layout

```tsx
<Form>
  <form onSubmit={form.handleSubmit(onSubmit)} className="space-y-6">
    {/* Each form section gets space-y-4 */}
    <div className="space-y-4">
      <FormField name="email" ... />
      <FormField name="password" ... />
    </div>
    
    {/* Submit button in its own section */}
    <Button type="submit" className="w-full">
      Sign In
    </Button>
  </form>
</Form>
```

### Validation Messages

- Use Zod schemas for type-safe validation
- Error messages display below the input field
- Keep messages concise and actionable
- Highlight requirements in descriptions:

```tsx
<FormDescription>
  Password must be at least 8 characters, include uppercase, 
  lowercase, number, and special character (!@#$%^&*)
</FormDescription>
```

---

## Buttons & Actions

### Button Variants

```tsx
// Primary (default)
<Button>Sign In</Button>

// Secondary
<Button variant="outline">Cancel</Button>

// Destructive (delete, remove)
<Button variant="destructive">Delete Account</Button>

// Ghost (minimal)
<Button variant="ghost">Clear</Button>

// Link (text-only)
<Button variant="link">Forgot password?</Button>
```

### Button Sizes

```tsx
<Button size="sm">Small Button</Button>
<Button size="default">Default Button</Button>
<Button size="lg">Large Button</Button>
```

### Full-Width Buttons

For primary actions in forms, always use full width:

```tsx
<Button type="submit" className="w-full">
  Continue
</Button>
```

### Loading States

```tsx
<Button disabled={isLoading} className="w-full">
  {isLoading ? (
    <>
      <Spinner className="mr-2 h-4 w-4" />
      Loading...
    </>
  ) : (
    'Sign In'
  )}
</Button>
```

### Button Groups

For related actions, group buttons with gap:

```tsx
<div className="flex gap-2">
  <Button className="flex-1" variant="outline">Cancel</Button>
  <Button className="flex-1">Continue</Button>
</div>
```

---

## Cards & Containers

### Card Pattern

All cards use consistent styling:

```tsx
<Card>
  <CardHeader>
    <CardTitle>Card Title</CardTitle>
    <CardDescription>Optional subtitle or description</CardDescription>
  </CardHeader>
  <CardContent className="space-y-4">
    {/* Content here */}
  </CardContent>
  <CardFooter className="flex justify-between">
    {/* Footer actions */}
  </CardFooter>
</Card>
```

### Card Spacing

- **CardHeader:** Default padding (p-6)
- **CardContent:** Space-y-4 for vertically stacked content
- **CardFooter:** Flex with justify-between for action alignment

### Card Examples

**Simple Content Card:**
```tsx
<Card>
  <CardHeader>
    <CardTitle>Profile Information</CardTitle>
  </CardHeader>
  <CardContent className="space-y-4">
    <div className="space-y-2">
      <p className="text-sm text-muted-foreground">Email</p>
      <p className="font-medium">user@example.com</p>
    </div>
  </CardContent>
</Card>
```

**Action Card:**
```tsx
<Card>
  <CardHeader>
    <CardTitle>Delete Account</CardTitle>
    <CardDescription>
      This action cannot be undone
    </CardDescription>
  </CardHeader>
  <CardFooter>
    <Button variant="destructive" className="w-full">
      Delete Account
    </Button>
  </CardFooter>
</Card>
```

---

## States & Interactions

### Hover States

Apply subtle hover effects to interactive elements:

```tsx
// Buttons
<Button className="hover:opacity-90 transition-opacity">
  Click me
</Button>

// Cards/Links
<div className="hover:bg-secondary/50 transition-colors cursor-pointer p-4">
  Clickable content
</div>
```

### Loading States

Always provide visual feedback during async operations:

```tsx
<Button disabled={isLoading}>
  {isLoading && <Spinner className="mr-2 h-4 w-4" />}
  {isLoading ? 'Loading...' : 'Submit'}
</Button>
```

### Focus States

Focus rings are automatically applied via CSS custom properties. Ensure sufficient contrast:

```tsx
/* Applied via globals.css base layer */
* {
  @apply border-border outline-ring/50;
}
```

### Disabled States

```tsx
// Buttons
<Button disabled>Disabled Button</Button>

// Form fields
<Input disabled placeholder="Disabled input" />

// Text
<p className="text-muted-foreground opacity-50">
  Disabled text
</p>
```

### Error & Success States

```tsx
// Error
<Alert variant="destructive">
  <AlertCircle className="h-4 w-4" />
  <AlertDescription>Something went wrong</AlertDescription>
</Alert>

// Success
<Alert className="border-green-600 bg-green-50">
  <AlertDescription className="text-green-900">
    Success message here
  </AlertDescription>
</Alert>
```

---

## Accessibility Guidelines

### WCAG Compliance

All components follow WCAG 2.1 AA standards:

- **Color contrast:** Minimum 4.5:1 for text
- **Focus indicators:** Visible focus rings on all interactive elements
- **Keyboard navigation:** All interactions accessible via keyboard
- **Screen readers:** Proper semantic HTML and ARIA attributes

### Best Practices

1. **Always include alt text for images:**
   ```tsx
   <img src="logo.png" alt="RideConnect logo" />
   ```

2. **Use semantic HTML:**
   ```tsx
   // ✅ Good
   <button onClick={handleClick}>Click me</button>
   <nav>Navigation</nav>
   <main>Content</main>
   
   // ❌ Avoid
   <div onClick={handleClick}>Click me</div>
   ```

3. **Label form fields properly:**
   ```tsx
   <label htmlFor="email">Email Address</label>
   <input id="email" type="email" />
   ```

4. **Use ARIA attributes when needed:**
   ```tsx
   <button aria-label="Close menu" onClick={close}>
     ×
   </button>
   ```

5. **Screen reader only text:**
   ```tsx
   <span className="sr-only">Loading...</span>
   ```

### Color & Contrast

- Never rely on color alone to convey information
- Use text with color for clarity:
  ```tsx
  // ✅ Good
  <div className="text-red-600">
    <AlertCircle className="inline mr-2" />
    Error occurred
  </div>
  
  // ❌ Avoid
  <div className="bg-red-600">Error</div> {/* Only color */}
  ```

---

## Implementation Guide

### Setting Up a New Page

1. **Create the page structure:**
   ```tsx
   // src/app/module-name/page.tsx
   export const metadata = {
     title: 'Page Title - RideConnect',
     description: 'Page description',
   };

   export default function ModulePage() {
     return (
       <div className="min-h-screen bg-gradient-to-br from-background to-secondary">
         {/* Page content */}
       </div>
     );
   }
   ```

2. **Use the Card pattern for containers:**
   ```tsx
   <div className="flex items-center justify-center min-h-screen p-4">
     <Card className="w-full max-w-md">
       <CardHeader>
         <CardTitle>Title</CardTitle>
       </CardHeader>
       <CardContent>
         {/* Content */}
       </CardContent>
     </Card>
   </div>
   ```

3. **Apply responsive design:**
   ```tsx
   <div className="p-4 md:p-6 lg:p-8">
     <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
       {/* Items */}
     </div>
   </div>
   ```

### Creating a New Component

1. **Use TypeScript interfaces:**
   ```tsx
   interface MyComponentProps {
     title: string;
     description?: string;
     isLoading?: boolean;
     onAction?: () => void;
   }

   export function MyComponent({
     title,
     description,
     isLoading,
     onAction,
   }: MyComponentProps) {
     return (
       {/* Component JSX */}
     );
   }
   ```

2. **Follow the spacing conventions:**
   ```tsx
   <div className="space-y-4">
     <h3 className="text-2xl font-semibold">{title}</h3>
     {description && (
       <p className="text-sm text-muted-foreground">{description}</p>
     )}
   </div>
   ```

3. **Apply consistent styling:**
   - Use CSS variables for colors
   - Use Tailwind utility classes
   - Use semantic HTML elements
   - Include proper ARIA attributes

### Color System Usage Checklist

When implementing a new feature:

- [ ] All text uses `text-foreground` or `text-muted-foreground`
- [ ] Primary buttons use `bg-primary text-primary-foreground`
- [ ] Cards use `bg-card`
- [ ] Borders use `border-border`
- [ ] No hardcoded colors (no `#fff`, `#000`, etc.)
- [ ] Dark mode tested and working
- [ ] Contrast ratios meet WCAG AA (4.5:1 minimum)

### Common Tailwind Classes to Use

```tsx
// Backgrounds
bg-background, bg-card, bg-secondary, bg-primary

// Text
text-foreground, text-muted-foreground, text-primary

// Spacing
p-4, m-4, gap-4, space-y-4

// Sizing
w-full, h-full, max-w-md, min-h-screen

// Responsive
md:grid-cols-2, lg:p-8

// States
hover:opacity-90, disabled:opacity-50, focus:ring-2

// Flexbox
flex, items-center, justify-between, gap-4

// Display
block, inline, hidden, flex, grid
```

---

## Component Library Reference

The following components are available in `src/components/ui/`:

- `Alert` - Alert messages with variants
- `Button` - Action buttons with multiple variants
- `Card` - Card container (CardHeader, CardContent, CardFooter, CardTitle, CardDescription)
- `Form` - React Hook Form integration with FormField, FormItem, FormLabel, FormControl, FormMessage
- `Input` - Text input field
- `Spinner` - Loading spinner
- And all other shadcn/ui components

For component usage details, refer to `src/lib/auth/README.md` or the shadcn/ui documentation.

---

## Design Evolution

As the RideConnect app grows, maintain consistency by:

1. **Documenting new patterns** in this guide
2. **Creating reusable components** in `src/components/`
3. **Maintaining the color palette** - don't add new colors
4. **Using the spacing scale** - avoid arbitrary spacing
5. **Keeping typography consistent** - no new font sizes without reason

For questions or updates to this guide, refer to the component code in `src/components/ui/` and the auth implementation as examples.
