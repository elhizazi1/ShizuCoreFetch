'use strict';
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

const root = path.resolve(__dirname, '..');
const read = relative => fs.readFileSync(path.join(root, relative), 'utf8');
const schema = JSON.parse(read('doc/schema.json'));
const api = require('../doc/builder-validation.js');
const example = JSON.parse(read('doc/shizu_store.json'));
assert.deepEqual(api.validate(example, schema), []);
const valid = {schema_version:1, app_name:'Fixture', package_name:'example.fixture',
  short_description:'Example', icon_url:'https://example.org/icon.png'};
assert.deepEqual(api.validate(valid, schema), []);
assert.deepEqual(api.validate({...valid,reproducible:true}, schema), []);
assert.deepEqual(api.validate({...valid,reproducible:{url:'https://example.org/proof'}}, schema), []);
for(const invalid of [{...valid, app_name:''}, {...valid,package_name:'bad'},
  {...valid,reproducible:{}},{...valid,reproducible:{url:'http://example.org/proof'}},
  {...valid,version_code:1.5},{...valid,unknown:true}, {...valid,tags:['a','a']}])
  assert.ok(api.validate(invalid,schema).length, JSON.stringify(invalid));

// Execute the form logic in a minimal DOM fixture. This is a unit test, not a browser layout test.
class Element {
  constructor() { this.value=''; this.checked=false; this.hidden=false; this.disabled=false;
    this.textContent=''; this.listeners={}; this.children=[]; this.classList={add(){},remove(){}}; }
  addEventListener(type, listener) { this.listeners[type]=listener; }
  fire(type) { this.listeners[type]?.({target:this}); }
  replaceChildren() { this.children=[]; }
  appendChild(x) { this.children.push(x); }
  remove() {}
  setAttribute(key,value) { this[key]=value; }
  click(){ this.clicked=true; }
}
(async()=>{
  const html = read('doc/builder.html');
  const elements = Object.fromEntries([...html.matchAll(/\bid="([^"]+)"/g)].map(x=>[x[1],new Element()]));
  elements.requires_shizuku.checked=true; elements.loc_selector.value='ar';
  const document = {getElementById(id){assert.ok(elements[id],id);return elements[id];},
    createElement(){return new Element();},body:new Element()};
  const context=vm.createContext({document,ShizuSchema:api,URL,console,
    fetch: async name=>{assert.equal(name,'schema.json');return{ok:true,json:async()=>schema};},
    encodeURIComponent, setTimeout, clearTimeout});
  const script=[...html.matchAll(/<script>([\s\S]*?)<\/script>/g)].at(-1)[1];
  vm.runInContext(script,context,{timeout:1000});
  await new Promise(resolve=>setImmediate(resolve));
  assert.equal(elements.downloadButton.disabled,true);
  for(const [id,value] of Object.entries(valid)) if(elements[id])elements[id].value=String(value);
  elements.builderForm.fire('input');
  assert.equal(elements.downloadButton.disabled,false);
  elements.reproducible.checked=true;elements.reproducible.fire('change');
  assert.equal(JSON.parse(elements.jsonOutput.textContent).reproducible,true);
  elements.reproducible_url.value='https://example.org/proof';
  elements.builderForm.fire('input');
  assert.deepEqual(JSON.parse(elements.jsonOutput.textContent).reproducible,{url:'https://example.org/proof'});
  elements.reproducible_url.value='http://example.org/proof';
  elements.builderForm.fire('input');assert.equal(elements.downloadButton.disabled,true);
  elements.reproducible_url.value='';elements.reproducible.checked=false;elements.reproducible.fire('change');
  assert.equal(elements.downloadButton.disabled,false);
  elements.loc_short_description.value='وصف تجريبي';elements.builderForm.fire('input');
  elements.loc_selector.value='de';elements.loc_selector.fire('change');
  elements.loc_short_description.value='Testbeschreibung';elements.builderForm.fire('input');
  elements.loc_selector.value='it';elements.loc_selector.fire('change');
  elements.loc_short_description.value='Descrizione di prova';elements.builderForm.fire('input');
  elements.loc_selector.value='ar';elements.loc_selector.fire('change');
  assert.equal(elements.loc_short_description.value,'وصف تجريبي');
  assert.deepEqual(Object.keys(JSON.parse(elements.jsonOutput.textContent).locales).sort(),['ar','de','it']);
  vm.runInContext('downloadJSON()',context);
  assert.equal(document.body.children.at(-1).download,'shizu_store.json');
  elements.app_name.value='';elements.builderForm.fire('input');
  const count=document.body.children.length;vm.runInContext('downloadJSON()',context);
  assert.equal(document.body.children.length,count);
  console.log('PASS: schema, reproducibility options, required-field gating, locale persistence, download gating');
})().catch(err=>{console.error(err);process.exitCode=1;});
