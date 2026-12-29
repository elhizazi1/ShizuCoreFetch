/* Small schema validator for the JSON Schema vocabulary used by this guide.
 * It is local and has no network or third-party runtime dependencies. */
(function (root) {
  'use strict';
  function validate(value, schema, path = '$') {
    const errors = [];
    const add = message => errors.push(path + ': ' + message);
    if (schema.oneOf) {
      const matches = schema.oneOf.filter(rule => validate(value, rule, path).length === 0);
      if (matches.length !== 1) add('must match exactly one allowed format');
    }
    const type = schema.type;
    const matches = !type || ({
      object: value !== null && typeof value === 'object' && !Array.isArray(value),
      array: Array.isArray(value), string: typeof value === 'string',
      boolean: typeof value === 'boolean', integer: Number.isInteger(value),
      number: typeof value === 'number' && Number.isFinite(value)
    })[type];
    if (!matches) { add('expected ' + type); return errors; }
    if (Object.hasOwn(schema, 'const') && value !== schema.const) add('expected ' + schema.const);
    if (schema.enum && !schema.enum.includes(value)) add('invalid choice');
    if (typeof value === 'string') {
      const length = Array.from(value).length;
      if (schema.minLength !== undefined && length < schema.minLength) add('too short');
      if (schema.maxLength !== undefined && length > schema.maxLength) add('maximum ' + schema.maxLength + ' characters');
      if (schema.pattern && !new RegExp(schema.pattern).test(value)) add('invalid format');
      if (schema.format === 'uri') {
        try {
          const url = new URL(value);
          if (/\s/.test(value) || ((url.protocol === 'https:' || url.protocol === 'http:') && !url.hostname)) throw new Error();
        } catch { add('not an absolute URI'); }
      }
      if (schema.format === 'email' && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value)) add('invalid email');
    }
    if (typeof value === 'number' && schema.minimum !== undefined && value < schema.minimum) add('minimum ' + schema.minimum);
    if (Array.isArray(value)) {
      if (schema.minItems !== undefined && value.length < schema.minItems) add('too few items');
      if (schema.maxItems !== undefined && value.length > schema.maxItems) add('maximum ' + schema.maxItems + ' items');
      if (schema.uniqueItems && new Set(value.map(item => JSON.stringify(item))).size !== value.length) add('duplicate items');
      if (schema.items) value.forEach((item, i) => errors.push(...validate(item, schema.items, path + '[' + i + ']')));
    } else if (value !== null && typeof value === 'object') {
      const properties = schema.properties || {};
      for (const key of schema.required || []) {
        if (!Object.hasOwn(value, key)) errors.push(path + '.' + key + ': required');
      }
      for (const [key, item] of Object.entries(value)) {
        if (Object.hasOwn(properties, key)) errors.push(...validate(item, properties[key], path + '.' + key));
        else if (schema.additionalProperties === false) errors.push(path + '.' + key + ': unknown field');
        else if (typeof schema.additionalProperties === 'object') errors.push(...validate(item, schema.additionalProperties, path + '.' + key));
      }
    }
    return errors;
  }
  const api = { validate };
  if (typeof module === 'object' && module.exports) module.exports = api;
  else root.ShizuSchema = api;
})(typeof globalThis === 'object' ? globalThis : this);
